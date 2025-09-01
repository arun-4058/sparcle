package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.catalyst.expressions.{ExpectsInputTypes, Expression, ExpressionDescription, Literal, TernaryExpression}
import org.apache.spark.sql.catalyst.expressions.codegen.CodegenFallback
import org.apache.spark.sql.catalyst.util.GenericArrayData
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{AbstractDataType, ArrayType, DataType, StringType}
import org.apache.spark.unsafe.types.UTF8String

import java.util.regex.Pattern

@ExpressionDescription(
  usage = "_FUNC_(text, delimiter [, replaced]) - splits string into array elements using" +
    " supplied delimiter and optional null string",
  examples = """
    Examples:
      > SELECT _FUNC_('xx~^~yy~^~zz~^~', '~^~', 'yy');
       ["xx",null,"zz",""]
  """,
  since = "0.1.0")
case class StringToArray(text: Expression, delimiter: Expression, replaced: Expression)
  extends TernaryExpression with CodegenFallback with ExpectsInputTypes {

  def this(text: Expression, delimiter: Expression) =
    this(text, delimiter, Literal.create(null, StringType))

  override def prettyName: String = "string_to_array"

  override def inputTypes: Seq[AbstractDataType] = Seq(StringType, StringType, StringType)

  override def dataType: DataType = ArrayType(StringType, containsNull = true)

  override def eval(input: InternalRow): Any = {
    val exprs = children
    val value1 = exprs.head.eval(input)
    if (value1 != null) {
      val tempValue2 = exprs(1).eval(input)
      val value2 = if (tempValue2 == null) UTF8String.EMPTY_UTF8 else tempValue2
      nullSafeEval(value1, value2, exprs(2).eval(input))
    } else {
      null
    }
  }

  override def nullSafeEval(string: Any, deli: Any, replaced: Any): Any = {
    val originalStr = string.asInstanceOf[UTF8String]
    val quotedDelimiter = Pattern.quote(deli.asInstanceOf[UTF8String].toString)
    val strings = if (replaced == null) {
      originalStr.split(UTF8String.fromString(quotedDelimiter), -1)
    } else {
      originalStr.toString.split(quotedDelimiter, -1).map {
        case s if UTF8String.fromString(s).equals(replaced) => null
        case s => UTF8String.fromString(s)
      }
    }
    val inited = if (UTF8String.EMPTY_UTF8.equals(deli)) strings.init else strings
    new GenericArrayData(inited.asInstanceOf[Array[Any]])
  }

  override def first: Expression = text

  override def second: Expression = delimiter

  override def third: Expression = replaced

  override protected def withNewChildrenInternal(
                                                  newFirst: Expression, newSecond: Expression, newThird: Expression): Expression = {
    copy(text = newFirst, delimiter = newSecond, replaced = newThird)
  }
}

object StringToArray {
  val fd: FunctionDescription = (
    new FunctionIdentifier("string_to_array"),
    ExpressionUtils.getExpressionInfo(classOf[StringToArray], "string_to_array"),
    (children: Seq[Expression]) => StringToArray(children.head, children(1), children.last))

}
