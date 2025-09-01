package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.FunctionIdentifier
import org.apache.spark.sql.catalyst.expressions.{Expression, ExpressionDescription, ImplicitCastInputTypes, TernaryExpression}
import org.apache.spark.sql.catalyst.expressions.codegen.CodegenFallback
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{AbstractDataType, DataType, IntegerType, StringType}
import org.apache.spark.unsafe.types.UTF8String

import java.util.regex.Pattern

@ExpressionDescription(
  usage = "_FUNC_(text, delimiter, field) - Split string on delimiter and return the given field" +
    " (counting from one).",
  examples = """
    Examples:
      > SELECT _FUNC_('abc~@~def~@~ghi', '~@~', 2);
       def
  """,
  since = "0.1.0")
case class SplitPart(text: Expression, delimiter: Expression, field: Expression)
  extends TernaryExpression with ImplicitCastInputTypes with CodegenFallback {

  override def prettyName: String = "split_part"

  override def inputTypes: Seq[AbstractDataType] = StringType :: StringType :: IntegerType :: Nil

  override def dataType: DataType = StringType

  override def nullSafeEval(text: Any, deli: Any, idx: Any): Any = {
    val string = text.asInstanceOf[UTF8String]
    val delimiterLit = Pattern.quote(deli.asInstanceOf[UTF8String].toString)
    val index = idx.asInstanceOf[Int]
    val strings: Array[UTF8String] = if (UTF8String.EMPTY_UTF8.equals(deli)) {
      Array(string)
    } else {
      string.split(UTF8String.fromString(delimiterLit), -1)
    }

    if (index > strings.size || index <= 0) {
      null
    } else {
      strings(index - 1)
    }
  }

  override def first: Expression = text

  override def second: Expression = delimiter

  override def third: Expression = field

  override protected def withNewChildrenInternal(
                                                  newFirst: Expression, newSecond: Expression, newThird: Expression): Expression = {
    copy(text = newFirst, delimiter = newSecond, field = newThird)
  }
}

object SplitPart {

  val fd: FunctionDescription = (
    new FunctionIdentifier("split_part"),
    ExpressionUtils.getExpressionInfo(classOf[SplitPart], "split_part"),
    (children: Seq[Expression]) => SplitPart(children.head, children(1), children.last))

}