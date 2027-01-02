package com.xune.guesssong.core

import com.xune.guesssong.game.BattleUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 对战结算页状态机的单测。
 *
 * 线上两个概率性 bug 都出自这里，所以用例重点写「失败场景」：
 * - 上一局点过返回，下一局结算必须照常出现（旧实现会跳过）
 * - 没点过返回，绝不能自动补发 back_lobby（旧实现会替用户返回）
 */
class BattleUiStateTest {

    @Test
    fun `本局没点过返回时显示结算卡`() {
        assertTrue(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 12, returnedKey = "",
            ),
        )
    }

    @Test
    fun `本局点过返回后不再显示结算卡`() {
        assertFalse(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 12,
                returnedKey = BattleUiState.roundKey("4930", 12),
            ),
        )
    }

    @Test
    fun `上一局点过返回不影响这一局（失败用例：线上跳过结算的根因）`() {
        val returnedLastRound = BattleUiState.roundKey("4930", 11)
        assertTrue(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 12, returnedKey = returnedLastRound,
            ),
        )
    }

    @Test
    fun `同房号不同题号互不干扰`() {
        assertFalse(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 12,
                returnedKey = BattleUiState.roundKey("4930", 12),
            ),
        )
        assertTrue(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 13,
                returnedKey = BattleUiState.roundKey("4930", 12),
            ),
        )
    }

    @Test
    fun `非结算阶段一律不显示结算卡`() {
        listOf("lobby", "uploading", "countdown", "playing", "reveal", null).forEach { phase ->
            assertFalse(
                "phase=$phase 不应显示结算卡",
                BattleUiState.shouldShowSettlement(
                    phase = phase, code = "4930", round = 12, returnedKey = "",
                ),
            )
        }
    }

    @Test
    fun `没点过返回时绝不补发 back_lobby（失败用例：线上自动回大厅的根因）`() {
        assertFalse(
            BattleUiState.shouldHealBackLobby(
                code = "4930", round = 12, returnedKey = "", serverSaysReturned = false,
            ),
        )
    }

    @Test
    fun `点过返回但服务端没记住时要补发`() {
        assertTrue(
            BattleUiState.shouldHealBackLobby(
                code = "4930", round = 12,
                returnedKey = BattleUiState.roundKey("4930", 12),
                serverSaysReturned = false,
            ),
        )
    }

    @Test
    fun `服务端已记住我返回时不要重复补发`() {
        assertFalse(
            BattleUiState.shouldHealBackLobby(
                code = "4930", round = 12,
                returnedKey = BattleUiState.roundKey("4930", 12),
                serverSaysReturned = true,
            ),
        )
    }

    @Test
    fun `上一局的返回标记不能触发这一局的补发（失败用例）`() {
        assertFalse(
            BattleUiState.shouldHealBackLobby(
                code = "4930", round = 12,
                returnedKey = BattleUiState.roundKey("4930", 11),
                serverSaysReturned = false,
            ),
        )
    }

    @Test
    fun `换房后旧标记不生效`() {
        val oldKey = BattleUiState.roundKey("1111", 3)
        assertTrue(
            BattleUiState.shouldShowSettlement(
                phase = "finished", code = "4930", round = 3, returnedKey = oldKey,
            ),
        )
        assertFalse(
            BattleUiState.shouldHealBackLobby(
                code = "4930", round = 3, returnedKey = oldKey, serverSaysReturned = false,
            ),
        )
    }
}
