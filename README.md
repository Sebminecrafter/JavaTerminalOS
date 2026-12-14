# JavaTerminalOS

> [!note]
> Not actually an OS (yet)

A simple terminal made in Java

> [!tip]
> Java is the best programming language

## Terminal input

The terminal supports interactive character input, cursor editing, command history, and Tab completion for built-in commands, aliases, and paths.

Commands can be joined with `|`. Use `<` to read command input from a file, `>` to replace a file, or `>>` to append:

```shell
echo "hello world" | tr a-z A-Z > output.txt
cat < input.txt | wc -l >> counts.txt
```
