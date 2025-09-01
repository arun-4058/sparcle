package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.FunctionIdentifier
import org.apache.spark.sql.catalyst.expressions.{ExpectsInputTypes, Expression, ExpressionDescription, UnaryExpression}
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.expressions.oraclesql.PostgreSQLIntervalUtils._
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{AbstractDataType, CalendarIntervalType, DataType}
import org.apache.spark.unsafe.types.CalendarInterval

import scala.util.control.NonFatal

abstract class IntervalJustifyLike(
                                   child: Expression,
                                   justify: CalendarInterval => CalendarInterval,
                                   justifyFuncName: String) extends UnaryExpression with ExpectsInputTypes {
  override def inputTypes: Seq[AbstractDataType] = Seq(CalendarIntervalType)

  override def dataType: DataType = CalendarIntervalType

  override def nullSafeEval(input: Any): Any = {
    try {
      justify(input.asInstanceOf[CalendarInterval])
    } catch {
      case NonFatal(_) => null
    }
  }

  override protected def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    nullSafeCodeGen(ctx, ev, child => {
      val iu = PostgreSQLIntervalUtils.getClass.getCanonicalName.stripSuffix("$")
      s"""
         |try {
         |  ${ev.value} = $iu.$justifyFuncName($child);
         |} catch (java.lang.ArithmeticException e) {
         |  ${ev.isNull} = true;
         |}
         |""".stripMargin
    })
  }

  override def prettyName: String = justifyFuncName
}

@ExpressionDescription(
  usage = "_FUNC_(expr) - Adjust interval so 30-day time periods are represented as months",
  examples = """
    Examples:
      > SELECT _FUNC_(interval '1 month -59 day 25 hour');
       -29 days 25 hours
  """,
  since = "0.1.0")
case class JustifyDays(child: Expression)
  extends IntervalJustifyLike(child, justifyDays, "justifyDays") {
  override protected def withNewChildInternal(newChild: Expression): Expression = {
    copy(child = newChild)
  }
}

@ExpressionDescription(
  usage = "_FUNC_(expr) - Adjust interval so 24-hour time periods are represented as days",
  examples = """
    Examples:
      > SELECT _FUNC_(interval '1 month -59 day 25 hour');
       1 months -57 days -23 hours
  """,
  since = "0.1.0")
case class JustifyHours(child: Expression)
  extends IntervalJustifyLike(child, justifyHours, "justifyHours") {
  override protected def withNewChildInternal(newChild: Expression): Expression = {
    copy(child = newChild)
  }
}

@ExpressionDescription(
  usage = "_FUNC_(expr) - Adjust interval using justifyHours and justifyDays, with additional" +
    " sign adjustments",
  examples = """
    Examples:
      > SELECT _FUNC_(interval '1 month -59 day 25 hour');
       -27 days -23 hours
  """,
  since = "0.1.0")
case class JustifyInterval(child: Expression)
  extends IntervalJustifyLike(child, justifyInterval, "justifyInterval") {
  override protected def withNewChildInternal(newChild: Expression): Expression = {
    copy(child = newChild)
  }
}


object IntervalJustifyLike {

  val justifyDays: FunctionDescription = (
    new FunctionIdentifier("justifyDays"),
    ExpressionUtils.getExpressionInfo(classOf[JustifyDays], "justifyDays"),
    (children: Seq[Expression]) => JustifyDays(children.head))

  val justifyHours: FunctionDescription = (
    new FunctionIdentifier("justifyHours"),
    ExpressionUtils.getExpressionInfo(classOf[JustifyDays], "justifyHours"),
    (children: Seq[Expression]) => JustifyHours(children.head))

  val justifyInterval: FunctionDescription = (
    new FunctionIdentifier("justifyInterval"),
    ExpressionUtils.getExpressionInfo(classOf[JustifyDays], "justifyInterval"),
    (children: Seq[Expression]) => JustifyInterval(children.head))
}
