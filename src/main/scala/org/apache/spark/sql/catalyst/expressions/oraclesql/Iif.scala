package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.catalyst.analysis.{TypeCheckResult, TypeCoercion}
import org.apache.spark.sql.catalyst.expressions._
import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodeGenerator, CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.trees.TernaryLike
import org.apache.spark.sql.catalyst.trees.TreePattern.{IF, TreePattern}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types._

/**
 * A native Spark expression that mimics Oracle's IIF function.
 * It evaluates a condition and returns either the true-value or the false-value.
 *
 * @param condition  The boolean condition expression.
 * @param trueValue  The expression to return if the condition is true.
 * @param falseValue The expression to return if the condition is false.
 */
@ExpressionDescription(
  usage = "_FUNC_(condition, true_value, false_value) - Returns true_value if condition is true, otherwise false_value.",
  examples = """
    Examples:
      > SELECT _FUNC_(true, 'yes', 'no');
       yes
      > SELECT _FUNC_(false, 'yes', 'no');
       no
      > SELECT _FUNC_(1 > 0, 100, 200);
       100
      > SELECT _FUNC_(null, 'yes', 'no');
       null
  """,
  since = "0.1.0")
case class Iif(condition: Expression, trueValue: Expression, falseValue: Expression)
  extends ComplexTypeMergingExpression with TernaryLike[Expression] {

  // Provides the pretty name for the function.
  override def prettyName: String = "iif"

  @transient
  override lazy val inputTypesForMerging: Seq[DataType] = {
    Seq(trueValue.dataType, falseValue.dataType)
  }

  override def first: Expression = condition
  override def second: Expression = trueValue
  override def third: Expression = falseValue

  override def nullable: Boolean = trueValue.nullable || falseValue.nullable

  final override val nodePatterns : Seq[TreePattern] = Seq(IF)

  override def checkInputDataTypes(): TypeCheckResult = {
    if (condition.dataType != BooleanType) {
      TypeCheckResult.TypeCheckFailure(
        "type of predicate expression in If should be boolean, " +
          s"not ${condition.dataType.catalogString}")
    } else if (!TypeCoercion.haveSameType(inputTypesForMerging)) {
      TypeCheckResult.TypeCheckFailure(s"differing types in '$sql' " +
        s"(${trueValue.dataType.catalogString} and ${falseValue.dataType.catalogString}).")
    } else {
      TypeCheckResult.TypeCheckSuccess
    }
  }

  override def eval(input: InternalRow): Any = {
    if (java.lang.Boolean.TRUE.equals(condition.eval(input))) {
      trueValue.eval(input)
    } else {
      falseValue.eval(input)
    }
  }

  // This method generates optimized Java source code for the expression.
  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    val condEval = condition.genCode(ctx)
    val trueEval = trueValue.genCode(ctx)
    val falseEval = falseValue.genCode(ctx)

    // The generated code handles null checks and the if-else logic.
    val code =
      code"""
            |${condEval.code}
            |boolean ${ev.isNull} = false;
            |${CodeGenerator.javaType(dataType)} ${ev.value} = ${CodeGenerator.defaultValue(dataType)};
            |if (!${condEval.isNull} && ${condEval.value}) {
            |  ${trueEval.code}
            |  ${ev.isNull} = ${trueEval.isNull};
            |  ${ev.value} = ${trueEval.value};
            |} else {
            |  ${falseEval.code}
            |  ${ev.isNull} = ${falseEval.isNull};
            |  ${ev.value} = ${falseEval.value};
            |}
       """.stripMargin
    ev.copy(code = code)
  }

  override def toString: String = s"if ($condition) $trueValue else $falseValue"

  override def sql: String = s"(IF(${condition.sql}, ${trueValue.sql}, ${falseValue.sql}))"


  // Standard method to create a new instance with updated children.
  override protected def withNewChildrenInternal(newFirst: Expression, newSecond: Expression, newThird: Expression): Expression =
    copy(condition = newFirst, trueValue = newSecond, falseValue = newThird)
}

object Iif {
  // This companion object registers the function with Spark's expression builder.
  val fd: FunctionDescription = (
    new FunctionIdentifier("iif"),
    ExpressionUtils.getExpressionInfo(classOf[Iif], "iif"),
    (children: Seq[Expression]) => Iif(children.head, children(1), children.last)
  )
}

