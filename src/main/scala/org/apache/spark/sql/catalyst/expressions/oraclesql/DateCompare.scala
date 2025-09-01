package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.catalyst.analysis.TypeCheckResult
import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.expressions.{BinaryExpression, Expression, ExpressionDescription}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{DataType, DateType, IntegerType}

import java.sql.Date

/**
 * A native Spark expression that mimics Oracle's DATE_COMPARE function.
 * It compares two date expressions and returns a numeric value.
 *
 * -1 if left < right
 * 0 if left = right
 * 1 if left > right
 * NULL if either input is NULL
 */
@ExpressionDescription(
  usage = "_FUNC_(date1, date2) - Compares two dates and returns -1, 0, or 1.",
  examples = """
    Examples:
      > SELECT _FUNC_('2023-01-01', '2023-01-02');
       -1
      > SELECT _FUNC_('2023-01-02', '2023-01-01');
       1
      > SELECT _FUNC_('2023-01-01', '2023-01-01');
       0
      > SELECT _FUNC_(null, '2023-01-01');
       null
  """,
  since = "0.1.0")
case class DateCompare(left: Expression, right: Expression) extends BinaryExpression {

  // The return type of the expression is an Integer.
  override def dataType: DataType = IntegerType

  // The result can be null if either of the input dates are nullable.
  override def nullable: Boolean = left.nullable || right.nullable

  // This method checks the data types of the input expressions.
  // It ensures both left and right expressions are of DateType.
  override def checkInputDataTypes(): TypeCheckResult = {
    if (left.dataType == DateType && right.dataType == DateType) {
      TypeCheckResult.TypeCheckSuccess
    } else {
      TypeCheckResult.TypeCheckFailure(
        s"function $prettyName requires two arguments of DateType, " +
          s"but got ${left.dataType.catalogString} and ${right.dataType.catalogString}.")
    }
  }

  // This method provides the logic for interpreted execution mode.
  // It is used for smaller datasets or when code generation is disabled.
  override def eval(input: InternalRow): Any = {
    // Evaluate the input expressions.
    val leftValue = left.eval(input)
    val rightValue = right.eval(input)

    // Handle nulls first as per the function's contract.
    if (leftValue == null || rightValue == null) {
      null
    } else {
      // Convert the internal values to java.sql.Date for comparison.
      val d1 = new Date(leftValue.asInstanceOf[Int].toLong * 1000 * 60 * 60 * 24)
      val d2 = new Date(rightValue.asInstanceOf[Int].toLong * 1000 * 60 * 60 * 24)

      // Perform the comparison and return the integer result.
      val result = d1.compareTo(d2)
      if (result < 0) -1
      else if (result > 0) 1
      else 0
    }
  }

  // This method generates optimized Java source code for the expression.
  // This is used for whole-stage code generation and provides better performance.
  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    val leftGen = left.genCode(ctx)
    val rightGen = right.genCode(ctx)
    val comparisonResult = ctx.freshName("comparisonResult")

    // The generated code handles null checks and date comparison logic.
    val code = code"""
      ${leftGen.code}
      ${rightGen.code}
      boolean ${ev.isNull} = ${leftGen.isNull} || ${rightGen.isNull};
      int ${ev.value} = 0;
      if (!${ev.isNull}) {
        int $comparisonResult = ((java.sql.Date)
            (new java.sql.Date(${leftGen.value}L * 1000L * 60L * 60L * 24L)))
            .compareTo((java.sql.Date)
            (new java.sql.Date(${rightGen.value}L * 1000L * 60L * 60L * 24L)));
        if ($comparisonResult < 0) {
          ${ev.value} = -1;
        } else if ($comparisonResult > 0) {
          ${ev.value} = 1;
        } else {
          ${ev.value} = 0;
        }
      }
    """
    ev.copy(code = code)
  }

  // Provides the pretty name for the function.
  override def prettyName: String = "date_compare"

  // This is a standard method to create a new instance with updated children.
  override protected def withNewChildrenInternal(
                                                  newLeft: Expression,
                                                  newRight: Expression): Expression =
    copy(left = newLeft, right = newRight)
}

object DateCompare {
  // This companion object registers the function with Spark's expression builder.
  // This allows the function to be called from Spark SQL and the DataFrame API.
  val fd: FunctionDescription = (
    new FunctionIdentifier("date_compare"),
    ExpressionUtils.getExpressionInfo(classOf[DateCompare], "date_compare"),
    (children: Seq[Expression]) => DateCompare(children.head, children.last)
  )
}
