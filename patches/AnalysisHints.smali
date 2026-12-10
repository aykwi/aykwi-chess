.class public final Ldev/chess/stockfish/AnalysisHints;
.super Ljava/lang/Object;
.source "AnalysisHints.smali"

# Used only when opening standalone analysis. The existing settings switch,
# stale-position guard, live-game restriction, move converter and painters remain active.
.method public static enable(Lcom/chess/settings/AssistanceSetup;)Lcom/chess/settings/AssistanceSetup;
    .locals 6

    move-object v0, p0

    invoke-virtual {p0}, Lcom/chess/settings/AssistanceSetup;->getShowEvaluation()Z
    move-result v1

    const/4 v2, 0x1

    invoke-virtual {p0}, Lcom/chess/settings/AssistanceSetup;->getShowThreats()Z
    move-result v3

    invoke-virtual {p0}, Lcom/chess/settings/AssistanceSetup;->getShowThinkingPath()Z
    move-result v4

    invoke-virtual {p0}, Lcom/chess/settings/AssistanceSetup;->getShowMoveFeedback()Z
    move-result v5

    invoke-virtual/range {v0 .. v5}, Lcom/chess/settings/AssistanceSetup;->copy(ZZZZZ)Lcom/chess/settings/AssistanceSetup;
    move-result-object v0

    const-string v1, "ChessStockfish"
    const-string v2, "Best-move arrows enabled for standalone analysis"
    invoke-static {v1, v2}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    return-object v0
.end method
