package tetris

import com.googlecode.lanterna.TerminalSize
import com.googlecode.lanterna.TextColor
import com.googlecode.lanterna.input.KeyType
import com.googlecode.lanterna.screen.TerminalScreen
import com.googlecode.lanterna.terminal.DefaultTerminalFactory
import com.googlecode.lanterna.graphics.TextGraphics
import com.googlecode.lanterna.SGR

object Main:
  def main(args: Array[String]): Unit =
    val terminal = new DefaultTerminalFactory().createTerminal()
    val screen = new TerminalScreen(terminal)
    screen.startScreen()
    screen.setCursorPosition(null)

    @volatile var state = GameState.initial()
    @volatile var running = true

    val boardStartX = 2
    val boardStartY = 1

    def drawBlock(tg: TextGraphics, x: Int, y: Int, color: TextColor): Unit =
      tg.setBackgroundColor(color)
      tg.putString(boardStartX + x * 2, boardStartY + y, "  ")

    def draw(): Unit =
      screen.clear()
      val tg = screen.newTextGraphics()

      // Draw borders
      tg.setBackgroundColor(TextColor.ANSI.DEFAULT)
      tg.setForegroundColor(TextColor.ANSI.WHITE)
      for y <- 0 to state.height do
        tg.putString(boardStartX - 1, boardStartY + y, "|")
        tg.putString(boardStartX + state.width * 2, boardStartY + y, "|")
      for x <- 0 until state.width * 2 + 2 do
        tg.putString(boardStartX - 1 + x, boardStartY + state.height, "-")

      // Draw board
      for
        y <- 0 until state.height
        x <- 0 until state.width
      do
        state.board(y)(x) match
          case Some(color) => drawBlock(tg, x, y, color)
          case None => ()

      // Draw current piece
      for p <- state.currentPiece.blocks do
        val x = state.piecePos.x + p.x
        val y = state.piecePos.y + p.y
        if y >= 0 && y < state.height && x >= 0 && x < state.width then
          drawBlock(tg, x, y, state.currentPiece.color)

      // Draw Score
      tg.setBackgroundColor(TextColor.ANSI.DEFAULT)
      tg.setForegroundColor(TextColor.ANSI.WHITE)
      tg.putString(boardStartX + state.width * 2 + 4, boardStartY, s"Score: ${state.score}")
      
      if state.gameOver then
        tg.putString(boardStartX + state.width * 2 + 4, boardStartY + 2, "GAME OVER!")
        tg.putString(boardStartX + state.width * 2 + 4, boardStartY + 3, "Press 'q' or ESC to quit.")

      screen.refresh()

    val lock = new Object()

    // Input loop in a separate thread
    val inputThread = new Thread(() => {
      while running do
        val keyStroke = screen.readInput()
        if keyStroke != null then
          lock.synchronized {
            keyStroke.getKeyType match
              case KeyType.ArrowLeft => state = state.moveLeft()
              case KeyType.ArrowRight => state = state.moveRight()
              case KeyType.ArrowUp => state = state.rotate()
              case KeyType.ArrowDown => state = state.moveDown()
              case KeyType.Enter => state = state.hardDrop()
              case KeyType.Escape => running = false
              case KeyType.Character =>
                if keyStroke.getCharacter == 'q' || keyStroke.getCharacter == 'Q' then running = false
              case _ => ()
          }
          draw()
    })
    inputThread.setDaemon(true)
    inputThread.start()

    // Game loop
    var lastTick = System.currentTimeMillis()
    while running do
      if !state.gameOver then
        val now = System.currentTimeMillis()
        if now - lastTick > 500 then
          lock.synchronized {
            state = state.moveDown()
          }
          lastTick = now
          draw()
      
      Thread.sleep(10)

    screen.stopScreen()
    terminal.close()
