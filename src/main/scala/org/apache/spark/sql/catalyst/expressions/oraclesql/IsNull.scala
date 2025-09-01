package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.catalyst.analysis.TypeCheckResult
import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.expressions.{Expression, ExpressionDescription, UnaryExpression}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{BooleanType, DataType}

/**
 * A native Spark expression that mimics Oracle's ISNULL function.
 * It checks if the given expression is null.
 */
@ExpressionDescription(
  usage = "_FUNC_(expr) - Returns TRUE if expr is NULL.",
  examples = """
    Examples:
      > SELECT _FUNC_(null);
       true
      > SELECT _FUNC_('hello');
       false
  """,
  since = "0.1.0")
case class IsNull(child: Expression) extends UnaryExpression {

  override def dataType: DataType = BooleanType

  override def nullable: Boolean = false

  override def checkInputDataTypes(): TypeCheckResult = TypeCheckResult.TypeCheckSuccess

  override def eval(input: InternalRow): Any = {
    child.eval(input) == null
  }

  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    val childGen = child.genCode(ctx)
    val code = code"""
      ${childGen.code}
      ${ev.value} = ${childGen.isNull};
      ${ev.isNull} = false;
    """
    ev.copy(code = code)
  }

  override def prettyName: String = "isnull"

  override protected def withNewChildInternal(newChildren: Expression): Expression = {
    copy(child = newChildren)
  }
}

object IsNull {
  val fd: FunctionDescription = (
    new FunctionIdentifier("isnull"),
    ExpressionUtils.getExpressionInfo(classOf[IsNull], "isnull"),
    (children: Seq[Expression]) => IsNull(children.head)
  )
}
