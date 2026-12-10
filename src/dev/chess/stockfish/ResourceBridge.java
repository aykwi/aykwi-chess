package dev.chess.stockfish;

import android.content.Context;

/** Resource lookup for normal APKs and clones whose resource namespace stayed com.chess. */
public final class ResourceBridge {
    public static int lookup(String name,String type) {
        Context context=(Context)FeatureIntegration.call("Utils","context");
        if (context==null) return 0;
        int result=context.getResources().getIdentifier(name,type,context.getPackageName());
        return result!=0?result:context.getResources().getIdentifier(name,type,"com.chess");
    }
}
