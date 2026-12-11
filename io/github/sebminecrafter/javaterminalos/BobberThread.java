package io.github.sebminecrafter.javaterminalos;

import java.util.concurrent.TimeUnit;

import static io.github.sebminecrafter.javaterminalos.IO.*;

public class BobberThread extends Thread {
    private boolean bobbing = true;
    
    public void run() {
        char b = bobber();
        while (bobbing) {
            print("\r" + b);
            try {
                TimeUnit.MILLISECONDS.sleep(500);
            } catch (InterruptedException _) {
                bobbing = false;
            }
            b = bobber(b);
        }
    }
}