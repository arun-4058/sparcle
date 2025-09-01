package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.FunctionIdentifier
import org.apache.spark.sql.catalyst.expressions.{Expression, ImplicitCastInputTypes, UnaryExpression}
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{AbstractDataType, DataType, Decimal, DecimalType, DoubleType, IntegerType, IntegralType, TypeCollection}

case class Scale(child: Expression) extends UnaryExpression with ImplicitCastInputTypes {
  override def dataType: DataType = IntegerType

  override def nullSafeEval(input: Any): Any = {
    child.dataType match {
      case _: DecimalType => input.asInstanceOf[Decimal].scale
      case _: IntegralType => 0
      case _ =>
        input.asInstanceOf[Double] match {
          case Double.NaN => null
          case a if a.isInfinite => null
          case _ => input.toString.drop(input.toString.indexOf('.')).length - 1
        }
    }
  }

  override protected def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    nullSafeCodeGen(ctx, ev, c =>
      child.dataType match {
        case _: DecimalType => s"${ev.value} = $c.scale();"
        case _: IntegralType => s"${ev.value} = 0;"
        case _ =>
          val sep = "\\."
          s"""
             | if (Double.isNaN($c) || Double.isInfinite($c)) {
             |   ${ev.isNull} = true;
             | } else{
             |   String tmp = Double.toString($c);
             |   int begin = tmp.indexOf((int) '.');
             |   ${ev.value} = tmp.substring(begin + 1).length();
             | }
             |""".stripMargin
      })
  }

  override def inputTypes: Seq[AbstractDataType] =
    Seq(TypeCollection(DoubleType, DecimalType, IntegralType))

  override protected def withNewChildInternal(newChild: Expression): Expression = {
    copy(child = newChild)
  }
}

object Scale {
  val fd: FunctionDescription = (
    new FunctionIdentifier("scale"),
    ExpressionUtils.getExpressionInfo(classOf[Scale], "scale"),
    (children: Seq[Expression]) => Scale(children.head))

}
