package com.xune.guesssong.game

/**
 * 对战结算页的显示 / 自愈判定（纯函数，方便单测）。
 *
 * 背景：线上出现过两个概率性现象——
 * 1) 一局打完，结算卡不出现（直接被跳过）；
 * 2) 结算卡出现后没点「返回等待房间」，自己跳回等待厅。
 *
 * 根因是同一个：用布尔值 [justReturnedLobby] 记录「用户点过返回」，
 * 这个标记只有在「处理到 finished 状态」时才复位；如果上一局双方都点过返回、
 * 服务端直接切回了 lobby，标记就跨局残留，下一局结算会被误判为「已看过」，
 * 随后自愈逻辑又把它当成「用户已返回」去补发 back_lobby，于是自动跳回大厅。
 *
 * 现在改成按「房号-题号」记录，并且把「显示结算」与「补发返回」拆成两个独立判定：
 * - 显示结算：这一局我还没点过返回
 * - 补发返回：这一局我点过返回，但服务端没记住（只兜这一种情况）
 */
object BattleUiState {
    /** 一局的唯一键：房号 + 题号 */
    fun roundKey(code: String, round: Int): String = "$code-$round"

    /**
     * 是否应该显示结算成绩单。
     * 注意：只要这一局没点过返回就必须显示，跨局残留的历史 key 不能影响它。
     */
    fun shouldShowSettlement(
        phase: String?,
        code: String,
        round: Int,
        returnedKey: String,
    ): Boolean {
        if (phase != "finished") return false
        return returnedKey != roundKey(code, round)
    }

    /**
     * 是否要补发 back_lobby。
     * 只有「用户真的点过这一局的返回」且「服务端还没记我返回」时才补——
     * 绝不能把「界面现在在大厅视图」当成用户意图。
     */
    fun shouldHealBackLobby(
        code: String,
        round: Int,
        returnedKey: String,
        serverSaysReturned: Boolean,
    ): Boolean {
        if (serverSaysReturned) return false
        return returnedKey == roundKey(code, round)
    }
}
