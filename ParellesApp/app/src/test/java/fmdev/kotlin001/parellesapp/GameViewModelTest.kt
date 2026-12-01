package fmdev.kotlin001.parellesapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GameViewModelTest {

    private lateinit var viewModel: GameViewModel

    @Before
    fun setUp() {
        viewModel = GameViewModel()
    }

    @Test
    fun initialState_has8CardsAndCorrectDefaults() {
        val uiState = viewModel.uiState.value
        assertEquals(8, uiState.cards.size)
        assertEquals(0, uiState.pairsFound)
        assertEquals(R.drawable.fondo_azul, uiState.backgroundRes)
        assertFalse(uiState.isProcessing)
        assertFalse(uiState.isGameOver)
    }

    @Test
    fun onCardClick_flipsFirstCardFaceUp() {
        viewModel.onCardClick(0)

        val updatedState = viewModel.uiState.value
        val updatedCard = updatedState.cards[0]
        assertEquals(CardState.FACE_UP, updatedCard.state)
        assertTrue(updatedCard.isVisible)
    }

    @Test
    fun resetGame_resetsCardsAndCounters() {
        viewModel.onCardClick(0)
        viewModel.resetGame()

        val resetState = viewModel.uiState.value
        assertEquals(8, resetState.cards.size)
        assertEquals(0, resetState.pairsFound)
        assertEquals(R.drawable.fondo_azul, resetState.backgroundRes)
        assertFalse(resetState.isProcessing)
        assertFalse(resetState.isGameOver)
    }
}
