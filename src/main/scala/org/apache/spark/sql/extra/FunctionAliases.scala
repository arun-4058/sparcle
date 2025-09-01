package org.apache.spark.sql.extra

import org.apache.spark.sql.catalyst.FunctionIdentifier
import org.apache.spark.sql.catalyst.expressions.{Concat, Conv, Expression, Levenshtein, Literal, StringLocate}

object FunctionAliases {

  /**
   * Returns the minimum number of edit operations
   * (insertions, deletions, substitutions and transpositions) required to
   * transform string1 into string2.
   *
   * @note only accepts two string arguments but not ci/cd/cs/ct
   *       for the relative cost of a edit operation.
   */
  val editDistance: FunctionDescription = {
    (new FunctionIdentifier("EDITDISTANCE"),
      ExpressionUtils.getExpressionInfo(classOf[Levenshtein], "EDITDISTANCE"),
      (children: Seq[Expression]) => Levenshtein(children.head, children.last))
  }

  /**
   * Returns the position in string_expression_1 where string_expression_2 starts.
   *
   * @note the argument order is opposite to spark's `position` function
   */
  val index: FunctionDescription = {
    (new FunctionIdentifier("index"),
      ExpressionUtils.getExpressionInfo(classOf[StringLocate], "index"),
      (children: Seq[Expression]) => StringLocate(children(1), children.head, Literal(1)))
  }

  val from_base: FunctionDescription = (
    new FunctionIdentifier("from_base"),
    ExpressionUtils.getExpressionInfo(classOf[Conv], "from_base"),
    (children: Seq[Expression]) => Conv(children.head, children.last, Literal(10)))

  val to_base: FunctionDescription = (
    new FunctionIdentifier("to_base"),
    ExpressionUtils.getExpressionInfo(classOf[Conv], "to_base"),
    (children: Seq[Expression]) => Conv(children.head, Literal(10), children.last))

  // array_cat
  val array_cat: FunctionDescription = (
    new FunctionIdentifier("array_cat"),
    ExpressionUtils.getExpressionInfo(classOf[Concat], "array_cat"),
    (children: Seq[Expression]) => Concat(children))

}
