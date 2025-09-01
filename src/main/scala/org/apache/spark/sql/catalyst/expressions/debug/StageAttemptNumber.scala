package org.apache.spark.sql.catalyst.expressions.debug

import org.apache.spark.sql.catalyst.FunctionIdentifier
import org.apache.spark.sql.catalyst.expressions.{Expression, ExpressionDescription}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{DataType, IntegerType}

// scalastyle:off line.size.limit
@ExpressionDescription(
  usage = """_FUNC_() - Get stage attemptNumber, How many times the stage that this task belongs to has been attempted.""",
  examples = "",
  since = "0.3.0",
  group = "misc_funcs",
  source = "built-in")
// scalastyle:on line.size.limit
case class StageAttemptNumber () extends TaskContextHelper {
  override def prettyName: String = "stage_attempt_num"
  override protected def func: () => Any = () => ctx.stageAttemptNumber()
  override protected def funcName: String = "stageAttemptNumber"
  override def dataType: DataType = IntegerType
}

object StageAttemptNumber {
  val fd: FunctionDescription = (
    new FunctionIdentifier("stage_attempt_num"),
    ExpressionUtils.getExpressionInfo(classOf[StageAttemptNumber], "stage_attempt_num"),
    (_: Seq[Expression]) => StageAttemptNumber())
}