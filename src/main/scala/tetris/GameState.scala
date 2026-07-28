package tetris

import com.googlecode.lanterna.TextColor

case class GameState(
  board: Vector[Vector[Option[TextColor]]],
  currentPiece: Tetromino,
  piecePos: Point,
  score: Int,
  gameOver: Boolean
):
  val width = 10
  val height = 20

  def isCollision(piece: Tetromino, pos: Point): Boolean =
    piece.blocks.exists { p =>
      val bx = pos.x + p.x
      val by = pos.y + p.y
      if (bx < 0 || bx >= width || by >= height) true
      else if (by >= 0 && board(by)(bx).isDefined) true
      else false
    }

  def moveLeft(): GameState =
    if gameOver then return this
    val newPos = piecePos + Point(-1, 0)
    if isCollision(currentPiece, newPos) then this
    else copy(piecePos = newPos)

  def moveRight(): GameState =
    if gameOver then return this
    val newPos = piecePos + Point(1, 0)
    if isCollision(currentPiece, newPos) then this
    else copy(piecePos = newPos)

  def moveDown(): GameState =
    if gameOver then return this
    val newPos = piecePos + Point(0, 1)
    if isCollision(currentPiece, newPos) then lockPiece()
    else copy(piecePos = newPos)

  def hardDrop(): GameState =
    if gameOver then return this
    var currentPos = piecePos
    while !isCollision(currentPiece, currentPos + Point(0, 1)) do
      currentPos = currentPos + Point(0, 1)
    copy(piecePos = currentPos).lockPiece()

  def rotate(): GameState =
    if gameOver then return this
    val rotated = currentPiece.rotateRight
    if isCollision(rotated, piecePos) then this
    else copy(currentPiece = rotated)

  def lockPiece(): GameState =
    var newBoard = board
    var isGameOver = gameOver
    for p <- currentPiece.blocks do
      val x = piecePos.x + p.x
      val y = piecePos.y + p.y
      if y < 0 then isGameOver = true
      else if y >= 0 && y < height && x >= 0 && x < width then
        val newRow = newBoard(y).updated(x, Some(currentPiece.color))
        newBoard = newBoard.updated(y, newRow)

    if isGameOver then copy(gameOver = true)
    else
      val (clearedBoard, linesCleared) = clearLines(newBoard)
      val nextPiece = Tetromino.random()
      val spawnPos = Point(width / 2, 0)
      val newState = copy(
        board = clearedBoard,
        currentPiece = nextPiece,
        piecePos = spawnPos,
        score = score + linesCleared * 100
      )
      if newState.isCollision(nextPiece, spawnPos) then
        newState.copy(gameOver = true)
      else
        newState

  private def clearLines(b: Vector[Vector[Option[TextColor]]]): (Vector[Vector[Option[TextColor]]], Int) =
    val fullLines = b.filter(row => row.forall(_.isDefined))
    val notFullLines = b.filter(row => !row.forall(_.isDefined))
    val newEmptyLines = Vector.fill(fullLines.size)(Vector.fill(width)(None))
    (newEmptyLines ++ notFullLines, fullLines.size)

object GameState:
  def initial(): GameState =
    GameState(
      board = Vector.fill(20)(Vector.fill(10)(None)),
      currentPiece = Tetromino.random(),
      piecePos = Point(5, 0),
      score = 0,
      gameOver = false
    )
