package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodeGenerator, CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.expressions.{BinaryExpression, Expression, ExpressionDescription, ImplicitCastInputTypes}
import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types._
import org.apache.spark.unsafe.types.UTF8String

@ExpressionDescription(
  usage = "_FUNC_(source_string, trim_chars) - Removes all leading characters specified in the trim_chars from source_string.",
  examples = """
    Examples:
      > SELECT _FUNC_('     Hello', ' ');
      Hello
      > SELECT _FUNC_('HelloWorld', 'HW');
      elloWorld
  """,
  since = "3.5.2")
case class LTrim(child: Expression, trimStr: Expression) extends BinaryExpression with ImplicitCastInputTypes {

  override def left: Expression = child
  override def right: Expression = trimStr

  override def inputTypes: Seq[AbstractDataType] = Seq(StringType, StringType)

  override def nullable: Boolean = child.nullable

  override def dataType: DataType = StringType

  override def prettyName: String = "ltrim"

  override protected def withNewChildrenInternal(newLeft: Expression, newRight: Expression): LTrim = copy(child = newLeft, trimStr = newRight)

  @transient private lazy val trimSet: Set[Char] = right.eval(null) match {
    case s: UTF8String => s.toString.toSet
    case _ => Set.empty[Char]
  }

  override def eval(input: InternalRow): Any = {
    val sourceString = left.eval(input).asInstanceOf[UTF8String]
    if (sourceString == null) {
      null
    } else {
      val trimChars = right.eval(input).asInstanceOf[UTF8String]
      val trimSet = if (trimChars == null) Set(' ') else trimChars.toString.toSet

      val source = sourceString.toString()
      var i = 0
      while (i < source.length && trimSet.contains(source.charAt(i))) {
        i += 1
      }
      UTF8String.fromString(source.substring(i))
    }
  }

  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    val sourceStr = left.genCode(ctx)
    val trimChars = right.genCode(ctx)

    val trimCharsTerm = "trimCharsTerm"
    val trimCharsSet = "trimCharsSet"

    ctx.addMutableState(
      "java.util.HashSet<Character>", trimCharsSet,
      _ => s"""$trimCharsSet = new java.util.HashSet<Character>();"""
    )

    val charClass = classOf[java.lang.Character].getName
    val stringClass = classOf[java.lang.String].getName

    val setCode = if (right.foldable) {
      val trimCharsValue = right.eval(InternalRow.apply()).asInstanceOf[UTF8String].toString
      s"""
        for (char c : "$trimCharsValue".toCharArray()) {
          $trimCharsSet.add(c);
        }
      """
    } else {
      s"""
        ${trimChars.code}
        if (!${trimChars.isNull}) {
          $stringClass $trimCharsTerm = ${trimChars.value}.toString();
          for (char c : $trimCharsTerm.toCharArray()) {
            $trimCharsSet.add(c);
          }
        }
      """
    }

    val body =
      s"""
      ${sourceStr.code}
      ${trimChars.code}

      ${ev.isNull} = ${sourceStr.isNull} || ${trimChars.isNull};
      ${ev.value} = ${CodeGenerator.defaultValue(dataType)};

      if (!${ev.isNull}) {
        $stringClass source = ${sourceStr.value}.toString();
        int i = 0;
        while (i < source.length() && $trimCharsSet.contains(source.charAt(i))) {
          i++;
        }
        ${ev.value} = org.apache.spark.unsafe.types.UTF8String.fromString(source.substring(i));
      }
      """

    ev.copy(code = code"$setCode$body")
  }
}

object LTrim {
  val fd: FunctionDescription = (
    new FunctionIdentifier("ltrim"),
    ExpressionUtils.getExpressionInfo(classOf[LTrim], "ltrim"),
    (children: Seq[Expression]) => LTrim(children.head, children.last)
  )
}
