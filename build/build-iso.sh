#!/bin/bash
set -euo pipefail

ROOT="/work"
BUILD="$ROOT/.cache/live-build"

echo "================================"
echo " Building JavaTerminalOS"
echo "================================"

# Verify runtime artifacts
for JAR in "$ROOT/target/javaterminalos-1.0.jar" \
"$ROOT/target/javaterminalos-1.0-terminal.jar"; do
    if [ ! -f "$JAR" ]; then
        echo "ERROR: Java application artifact not found: $JAR"
        exit 1
    fi
done

# Keep live-build's download cache between Docker runs.
mkdir -p "$BUILD"
find "$BUILD" -mindepth 1 -maxdepth 1 ! -name cache -exec rm -rf -- {} +

cd "$BUILD"

# Configure Debian Live
lb config \
--distribution trixie \
--architectures amd64 \
--binary-images iso-hybrid \
--debian-installer false \
--cache true \
--cache-packages true \
--cache-stages bootstrap \
--bootappend-live "boot=live components init=/sbin/init noplymouth nosplash nomodeset vga=normal panic=-1"

# ==========================================
# Bootloader configuration
# ==========================================

# Copy original bootloader templates FIRST
mkdir -p config/bootloaders

cp -a /usr/share/live/build/bootloaders/. \
config/bootloaders/

# Keep both BIOS and UEFI boot menus text-only.
cat > config/bootloaders/grub-pc/theme.cfg <<'EOF'
set color_normal=light-gray/black
set color_highlight=white/dark-gray
set menu_color_normal=cyan/blue
set menu_color_highlight=white/blue
EOF
cat > config/bootloaders/grub-pc/config.cfg <<'EOF'
set default=0
set gfxpayload=text
terminal_output console
EOF
sed -i 's/vesamenu\.c32/menu.c32/g' \
config/bootloaders/isolinux/isolinux.cfg \
config/bootloaders/syslinux/syslinux.cfg
sed -i '/^menu[[:space:]]\+background[[:space:]]/d' \
config/bootloaders/syslinux_common/stdmenu.cfg
find config/bootloaders -type f \( -iname '*splash*' -o -iname '*vesamenu*' \) -delete
find config/bootloaders -type f \( -name '*.cfg' -o -name '*.txt' \) -exec sed -i \
-e '/^desktop-image:/d' \
-e '/^background:/d' \
-e '/^[[:space:]]*menu[[:space:]]\+background[[:space:]]\+/d' {} +
find config/bootloaders -type f \( -name '*.cfg' -o -name '*.txt' \) -exec sed -i \
-e 's/vesamenu\.c32/menu.c32/g' \
-e '/^[[:space:]]*insmod[[:space:]]\+\(gfxterm\|png\|efi_gop\|efi_uga\|video_bochs\|video_cirrus\|all_video\)/d' \
-e 's/^[[:space:]]*terminal_output[[:space:]]\+.*/terminal_output console/' \
-e 's/^[[:space:]]*set[[:space:]]\+gfxpayload=.*/set gfxpayload=text/' \
-e '/^[[:space:]]*set[[:space:]]\+theme=/d' {} +

# Configure GRUB (UEFI)
GRUB_CFG="config/bootloaders/grub-pc/grub.cfg"

if [ -f "$GRUB_CFG" ]; then
    # Automatically boot immediately
    if grep -qE '^[[:space:]]*set timeout=' "$GRUB_CFG"; then
        sed -i -E \
        's/^[[:space:]]*set timeout=.*/set timeout=0/' \
        "$GRUB_CFG"
    else
        sed -i '1i set timeout=0' "$GRUB_CFG"
    fi
    
    # Hide the menu countdown
    if grep -qE '^[[:space:]]*set timeout_style=' "$GRUB_CFG"; then
        sed -i -E \
        's/^[[:space:]]*set timeout_style=.*/set timeout_style=hidden/' \
        "$GRUB_CFG"
    else
        sed -i '1i set timeout_style=hidden' "$GRUB_CFG"
    fi
    
    # Avoid GRUB's graphical fallback background when no splash image is present.
    printf '\nterminal_output console\n' >> "$GRUB_CFG"
else
    echo "ERROR: GRUB configuration not found!"
    exit 1
fi

# Configure ISOLINUX (BIOS)
ISOLINUX_CFG="config/bootloaders/isolinux/isolinux.cfg"

if [ -f "$ISOLINUX_CFG" ]; then
    # Syslinux timeout is measured in tenths of a second.
    # 1 = 0.1 seconds.
    if grep -qE '^[[:space:]]*timeout[[:space:]]' "$ISOLINUX_CFG"; then
        sed -i -E \
        's/^[[:space:]]*timeout[[:space:]].*/timeout 1/' \
        "$ISOLINUX_CFG"
    else
        echo "timeout 1" >> "$ISOLINUX_CFG"
    fi
else
    echo "ERROR: ISOLINUX configuration not found!"
    exit 1
fi

# Configure packages
mkdir -p config/package-lists

cat > config/package-lists/javaterminalos.list.chroot <<'EOF'
openjdk-25-jre-headless
bash
coreutils
util-linux
EOF

# Remove the default service manager and splash screen from the live system.
mkdir -p config/hooks/normal
cat > config/hooks/normal/0999-remove-systemd-plymouth.hook.chroot <<'EOF'
#!/bin/sh
set -e
apt-get purge -y --allow-remove-essential systemd systemd-sysv plymouth plymouth-themes
apt-mark manual sudo
cat > /sbin/init <<'INIT_EOF'
#!/bin/sh
exec /usr/bin/java -cp /usr/lib/javaterminalos/terminal.jar io.github.sebminecrafter.javaterminalos.init.Init
INIT_EOF
chmod 0755 /sbin/init
EOF
chmod 0755 config/hooks/normal/0999-remove-systemd-plymouth.hook.chroot

# Install Java application artifacts in the system library directory
mkdir -p config/includes.chroot/usr/lib/javaterminalos

cp "$ROOT/target/javaterminalos-1.0-terminal.jar" \
config/includes.chroot/usr/lib/javaterminalos/terminal.jar
cp "$ROOT/target/javaterminalos-1.0.jar" \
config/includes.chroot/usr/lib/javaterminalos/

# Install OS and service-manager configuration
mkdir -p config/includes.chroot/etc/javaterminalos

cp "$ROOT/target/classes/etc/javaterminalos/system.conf" \
config/includes.chroot/etc/javaterminalos/system.conf

# Build ISO
echo "Building Linux filesystem and ISO..."

lb build

# live-build bundles vesamenu.c32 by default, so add the plain-text menu module explicitly.
cp /usr/lib/syslinux/modules/bios/menu.c32 binary/isolinux/menu.c32

# Repack once more without live-build splash assets.
find binary -type f -iname '*splash*' -delete
find binary -type f \( -name '*.cfg' -o -name '*.txt' \) -exec sed -i \
-e '/^desktop-image:/d' \
-e '/^background:/d' \
-e '/^[[:space:]]*menu[[:space:]]\+background[[:space:]]\+/d' \
-e 's/vesamenu\.c32/menu.c32/g' \
-e '/^[[:space:]]*insmod[[:space:]]\+\(gfxterm\|png\|efi_gop\|efi_uga\|video_bochs\|video_cirrus\|all_video\)/d' \
-e 's/^[[:space:]]*terminal_output[[:space:]]\+.*/terminal_output console/' \
-e 's/^[[:space:]]*set[[:space:]]\+gfxpayload=.*/set gfxpayload=text/' {} +
sed -i '/splash/d' binary/sha256sum.txt
rm -f .build/binary_iso
rm -f live-image-amd64.hybrid.iso
lb binary_iso

# Copy only the finished ISO to the host
mkdir -p "$ROOT/target"

cp live-image-amd64.hybrid.iso \
"$ROOT/target/JavaTerminalOS.iso"

echo "================================"
echo " ISO successfully generated!"
echo " $ROOT/target/JavaTerminalOS.iso"
echo "================================"
