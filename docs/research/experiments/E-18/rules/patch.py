"""Copy server/rules and server/runtime sources and apply the browser adapters the TeaVM spike needs.
usage: python patch.py <server dir> <output dir>"""
import difflib, pathlib, re, shutil, sys
server, out = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
shutil.rmtree(out, ignore_errors=True)
for module in ('rules', 'runtime'):
    shutil.copytree(server / module / 'src/main/java', out, dirs_exist_ok=True)
helper = out / 'lunadust/content/ContentText.java'
helper.write_text('''package lunadust.content;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** UTF-8 file text and lower-case hex without Files.readString or HexFormat (absent from the TeaVM class library). */
public final class ContentText {
    private ContentText() {
    }

    public static String read(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }

    public static String hex(byte[] bytes) {
        var text = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            text.append(Character.forDigit((value >> 4) & 0xF, 16)).append(Character.forDigit(value & 0xF, 16));
        }
        return text.toString();
    }
}
''', encoding='utf-8')
changes = {}
for file in out.rglob('*.java'):
    text = original = file.read_text(encoding='utf-8')
    text = text.replace('Files.readString(', 'lunadust.content.ContentText.read(')
    text = text.replace('HexFormat.of().formatHex(', 'lunadust.content.ContentText.hex(')
    text = re.sub(r'import java\.util\.HexFormat;\n', '', text)
    if file.name == 'LocalSettlement.java':
        # One Worker owns the save (the browser enforces it with a Web Lock), so no OS file lock is needed here.
        text = re.sub(r'var lock = file\.resolveSibling.*?\n        \}\n', 'return operation.apply(read());\n', text, flags=re.S)
        text = re.sub(r'try \(var output = FileChannel\.open\(staged.*?\n            \}\n', 'Files.write(staged, bytes);\n', text, flags=re.S)
    if file.name == 'CantoDungeon.java':
        # Seed cursors share the save's single-Worker ownership, so the OS file lock goes the same way.
        text = text.replace('        Path lock = cursor.resolveSibling(cursor.getFileName() + ".lock");\n', '')
        text = text.replace('''        try (var channel = FileChannel.open(lock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var held = channel.lock()) {''', '        try {')
    if text != original:
        diff = difflib.unified_diff(original.splitlines(), text.splitlines(), n=0)
        changes[str(file.relative_to(out))] = sum(1 for line in diff if line[:1] in '+-' and line[:3] not in ('+++', '---'))
        file.write_text(text, encoding='utf-8')
for name, count in sorted(changes.items()):
    print(f'{count:3d} diff lines  {name}')
