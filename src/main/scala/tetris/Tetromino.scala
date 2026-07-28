package tetris

import com.googlecode.lanterna.TextColor

enum Shape:
  case I, J, L, O, S, T, Z

case class Point(x: Int, y: Int):
  def +(other: Point): Point = Point(x + other.x, y + other.y)

case class Tetromino(shape: Shape, blocks: List[Point], color: TextColor):
  def rotateRight: Tetromino =
    if shape == Shape.O then this
    else copy(blocks = blocks.map(p => Point(-p.y, p.x)))
  
  def rotateLeft: Tetromino =
    if shape == Shape.O then this
    else copy(blocks = blocks.map(p => Point(p.y, -p.x)))

object Tetromino:
  def apply(shape: Shape): Tetromino = shape match
    case Shape.I => Tetromino(shape, List(Point(-1, 0), Point(0, 0), Point(1, 0), Point(2, 0)), TextColor.ANSI.CYAN)
    case Shape.J => Tetromino(shape, List(Point(-1, -1), Point(-1, 0), Point(0, 0), Point(1, 0)), TextColor.ANSI.BLUE)
    case Shape.L => Tetromino(shape, List(Point(1, -1), Point(-1, 0), Point(0, 0), Point(1, 0)), TextColor.ANSI.YELLOW)
    case Shape.O => Tetromino(shape, List(Point(0, 0), Point(1, 0), Point(0, 1), Point(1, 1)), TextColor.ANSI.YELLOW)
    case Shape.S => Tetromino(shape, List(Point(0, 0), Point(1, 0), Point(-1, 1), Point(0, 1)), TextColor.ANSI.GREEN)
    case Shape.T => Tetromino(shape, List(Point(0, 0), Point(-1, 0), Point(1, 0), Point(0, 1)), TextColor.ANSI.MAGENTA)
    case Shape.Z => Tetromino(shape, List(Point(-1, 0), Point(0, 0), Point(0, 1), Point(1, 1)), TextColor.ANSI.RED)

  def random(): Tetromino =
    val shapes = Shape.values
    apply(shapes(scala.util.Random.nextInt(shapes.length)))
