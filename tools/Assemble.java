import java.nio.file.*;
import java.io.File;
import brut.androlib.smali.SmaliBuilder;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.writer.builder.DexBuilder;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;

public class Assemble {
    public static void main(String[] args) throws Exception {
        // Original APK uses DEX 039 (API 28); apktool's embedded writer maps up to API 35.
        DexBuilder dex = new DexBuilder(new Opcodes(28));
        SmaliBuilder smali = new SmaliBuilder(28);
        try (var paths = Files.walk(Path.of(args[0]))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".smali")).sorted().toList()) {
                if (!smali.buildFile(path.toFile(), dex)) throw new IllegalStateException("Cannot assemble " + path);
            }
        }
        dex.writeTo(new FileDataStore(new File(args[1])));
    }
}
