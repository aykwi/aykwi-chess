import java.io.File;
import java.lang.reflect.Constructor;
import java.util.Arrays;
import app.morphe.patcher.dex.SdkDexVerifier;

/** Run the same SDK verifier on the original and patched DEX directories. */
public final class VerifyMorpheDex {
    public static void main(String[] args) throws Exception {
        SdkDexVerifier verifier = null;
        for (Constructor<?> constructor : SdkDexVerifier.class.getConstructors()) {
            if (constructor.getParameterCount() == 4)
                verifier = (SdkDexVerifier) constructor.newInstance(new File(args[0]), null, 2, null);
        }
        if (verifier == null) throw new IllegalStateException("Verifier constructor not found");
        File directory = new File(args[2]);
        if (args[1].equals("hierarchy")) verifier.verifyDexDirectory(directory);
        else {
            File[] files = directory.listFiles((parent, name) -> name.matches("classes\\d*\\.dex"));
            if (files == null || files.length == 0) throw new IllegalStateException("No DEX files");
            Arrays.sort(files);
            for (File file : files) verifier.verifyDexFile(file);
            System.out.println("PASS: SDK dexdump/d8 verification of " + files.length + " DEX files");
        }
    }
}
