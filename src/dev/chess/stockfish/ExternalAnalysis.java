package dev.chess.stockfish;

import java.util.*;

/** Routes valid post-game cloud results to the mod's one ranked-arrow renderer. */
public final class ExternalAnalysis {
    public static void receive(String fen,Object result) {
        if(result==null || !GlobalOverlay.standardFen(fen)) return;
        try {
            if(!(Boolean)FeatureIntegration.invoke(result,result.getClass().getName(),"valid")) return;
            Object raw=FeatureIntegration.field(result,"moves");
            if(!(raw instanceof List)) return;
            List<String> roots=new ArrayList<>();
            for(Object move:(List<?>)raw) if(move instanceof String) roots.add((String)move);
            GlobalOverlay.acceptExternal(fen,Collections.unmodifiableList(roots));
        }catch(RuntimeException error){android.util.Log.w("ChessFeatures","External analysis rejected",error);}
    }
}
