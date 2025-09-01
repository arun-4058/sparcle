package org.apache.spark.sql.catalyst.expressions.oraclesql

import org.apache.spark.sql.catalyst.analysis.TypeCheckResult
import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}

///**
// * A native Spark expression that mimics Oracle's DECODE function.
// * It compares an expression to a series of search values and returns the
// * corresponding result, with an optional default value.
// *
// * @param children A sequence of expressions: (expression, search1, result1, search2, result2, ..., [default])
// */
//@ExpressionDescription(
//  usage = "_FUNC_(expr, search1, result1, [search2, result2, ...], [default]) - Compares expr to searches and returns the corresponding result.",
//  examples = """
//    Examples:
//      > SELECT _FUNC_('A', 'A', 'Apple', 'B', 'Banana', 'Unknown');
//       Apple
//      > SELECT _FUNC_('C', 'A', 'Apple', 'B', 'Banana', 'Unknown');
//       Unknown
//      > SELECT _FUNC_(100, 100, 'Exact', 200, 'Double', 'Other');
//       Exact
//  """,
//  since = "0.1.0")
//case class Decode(children: Seq[Expression]) extends Expression {
//
//  // The final data type is the common type of all result and default expressions.
//  override lazy val dataType: DataType = {
//    // Collect all result and default expressions to find a common type.
//    val valueExprs = children.drop(1).grouped(2).map(_(1)).toSeq ++ (if (children.drop(1).size % 2 != 0) Seq(children.last) else Seq.empty)
//    TypeCoercion.findWiderCommonType(valueExprs.map(_.dataType)) match {
//      case Some(dt) => dt
//      case None => throw new IllegalStateException(s"Cannot find common type for result and default expressions.")
//    }
//  }
//
//  // The result is nullable if any of the input expressions are nullable.
//  override def nullable: Boolean = children.exists(_.nullable)
//
//  // This method checks the data types of all input expressions.
//  override def checkInputDataTypes(): TypeCheckResult = {
//    // The number of children must be at least 3 (expr, search1, result1).
//    if (children.size < 3) {
//      return TypeCheckResult.TypeCheckFailure(
//        s"function $prettyName requires at least 3 arguments.")
//    }
//    // There must be an odd number of arguments.
//    if (children.size % 2 == 0) {
//      return TypeCheckResult.TypeCheckFailure(
//        s"function $prettyName requires an odd number of arguments.")
//    }
//
//    // Check that all search and result values are compatible.
//    val expr = children.head
//    val searchResults = children.drop(1)
//    val searches = searchResults.grouped(2).map(_.head).toSeq
//    val commonSearchType = TypeCoercion.findWiderCommonType(expr.dataType +: searches.map(_.dataType))
//    if (commonSearchType.isEmpty) {
//      return TypeCheckResult.TypeCheckFailure(
//        s"Cannot find common type for expression and search values.")
//    }
//
//    // Check that all result and default values are compatible.
//    val results = searchResults.grouped(2).map(_(1)).toSeq
//    val default = if (searchResults.size % 2 != 0) Seq(searchResults.last) else Seq.empty
//    val commonResultType = TypeCoercion.findWiderCommonType(results.map(_.dataType) ++ default.map(_.dataType))
//    if (commonResultType.isEmpty) {
//      return TypeCheckResult.TypeCheckFailure(
//        s"Cannot find common type for result values.")
//    }
//
//    TypeCheckResult.TypeCheckSuccess
//  }
//
//  // Provides the logic for interpreted execution mode.
//  override def eval(input: InternalRow): Any = {
//    // Evaluate the main expression once.
//    val exprValue = children.head.eval(input)
//    if (exprValue == null) {
//      null
//    } else {
//      // Iterate through search-result pairs.
//      val searchResults = children.drop(1).grouped(2).toSeq
//      for (pair <- searchResults) {
//        val searchValue = pair(0).eval(input)
//        val resultValue = pair(1).eval(input)
//        // Check for match.
//        if (exprValue.equals(searchValue)) {
//          return resultValue
//        }
//      }
//      // Return default value if present.
//      if (children.size % 2 != 0) {
//        children.last.eval(input)
//      } else {
//        null
//      }
//    }
//  }
//
//  // Generates optimized Java source code for the expression.
//  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
//    val exprGen = children.head.genCode(ctx)
//    val exprValue = ctx.freshName("exprValue")
//    val exprIsNotNull = ctx.freshName("exprIsNotNull")
//
//    val code = new StringBuilder
//    code.append(code"""
//      ${exprGen.code}
//      boolean $exprIsNotNull = !${exprGen.isNull};
//      Object $exprValue = null;
//      if ($exprIsNotNull) {
//        $exprValue = ${exprGen.value};
//      }
//
//      boolean ${ev.isNull} = true;
//      ${CodeGenerator.javaType(dataType)} ${ev.value} = ${CodeGenerator.defaultValue(dataType)};
//    """)
//
//    // Generate if-else if blocks for each search-result pair.
//    val searchResults = children.drop(1).grouped(2).toSeq
//    var firstCondition = true
//    for (pair <- searchResults) {
//      val searchGen = pair.head.genCode(ctx)
//      val resultGen = pair(1).genCode(ctx)
//      code.append(code"""
//      ${searchGen.code}
//      ${if (firstCondition) "if" else "else if"} ($exprIsNotNull && !${searchGen.isNull} && $exprValue.equals(${searchGen.value})) {
//        ${resultGen.code}
//        ${ev.isNull} = ${resultGen.isNull};
//        ${ev.value} = ${resultGen.value};
//      }
//      """)
//      firstCondition = false
//    }
//
//    // Generate code for the default value if it exists.
//    if (children.size % 2 != 0) {
//      val defaultGen = children.last.genCode(ctx)
//      code.append(code"""
//      else {
//        ${defaultGen.code}
//        ${ev.isNull} = ${defaultGen.isNull};
//        ${ev.value} = ${defaultGen.value};
//      }
//      """)
//    }
//
//    ev.copy(code = Code.apply(code.toString()))
//  }
//
//  // Standard method to create a new instance with updated children.
//  override protected def withNewChildrenInternal(newChildren: IndexedSeq[Expression]): Expression = {
//    copy(children = newChildren)
//  }
//}
//
//object Decode {
//  // This companion object registers the function with Spark's expression builder.
//  val fd: FunctionDescription = (
//    new FunctionIdentifier("decode"),
//    ExpressionUtils.getExpressionInfo(classOf[Decode], "decode"),
//    (children: Seq[Expression]) => Decode(children)
//  )
//}



import org.apache.spark.sql.catalyst.expressions.{Expression, ExpressionDescription}
import org.apache.spark.sql.types.{DataType, NullType}

///**
// * A native Spark expression that mimics Oracle's DECODE function.
// * It compares an expression to each search value and returns the corresponding result.
// *
// * If no match is found, the default value is returned if provided; otherwise, NULL is returned.
// */
//@ExpressionDescription(
//  usage = "_FUNC_(expr, search1, result1, ..., [default]) - Compares expr to each search value and returns the corresponding result.",
//  examples = """
//    Examples:
//      > SELECT _FUNC_(1, 1, 'one', 2, 'two', 'default');
//       'one'
//      > SELECT _FUNC_(3, 1, 'one', 2, 'two', 'default');
//       'default'
//      > SELECT _FUNC_(3, 1, 'one', 2, 'two');
//       null
//  """,
//  since = "0.1.0")
//case class Decode(expression: Expression, searchResults: Seq[Expression]) extends Expression {
//
//  // Ensure there's an even number of searchResults (search and result pairs) or an odd number with the last being the default
//  assert(searchResults.size % 2 == 0 || searchResults.size % 2 == 1, "Invalid number of arguments for DECODE function")
//
//  // Determine the return type based on the result expressions
//  override def dataType: DataType = {
//    val resultTypes = searchResults.grouped(2).map(_.last).toSeq
//    if (resultTypes.nonEmpty) {
//      resultTypes.head.dataType
//    } else {
//      NullType
//    }
//  }
//
//  // Nullable if any of the result expressions are nullable or if the default is nullable
//  override def nullable: Boolean = {
//    val resultExpressions = searchResults.grouped(2).map(_.last).toSeq
//    resultExpressions.exists(_.nullable) || (searchResults.size % 2 == 1 && searchResults.last.nullable)
//  }
//
//  override def checkInputDataTypes(): TypeCheckResult = {
//    // Check that all search expressions have the same data type as the first expression
//    val firstType = expression.dataType
//    val searchTypes = searchResults.grouped(2).map(_.head).toSeq
//    if (searchTypes.forall(_.dataType == firstType)) {
//      // Check that all result expressions have the same data type
//      val resultTypes = searchResults.grouped(2).map(_.last).toSeq
//      if (searchResults.size % 2 == 1) {
//        // If there's a default value, include it in the result types
//        if (resultTypes.forall(_.dataType == resultTypes.head.dataType)) {
//          TypeCheckResult.TypeCheckSuccess
//        } else {
//          TypeCheckResult.TypeCheckFailure(
//            s"All result expressions must have the same data type, but got ${resultTypes.map(_.dataType.catalogString).mkString(", ")}.")
//        }
//      } else {
//        if (resultTypes.forall(_.dataType == resultTypes.head.dataType)) {
//          TypeCheckResult.TypeCheckSuccess
//        } else {
//          TypeCheckResult.TypeCheckFailure(
//            s"All result expressions must have the same data type, but got ${resultTypes.map(_.dataType.catalogString).mkString(", ")}.")
//        }
//      }
//    } else {
//      TypeCheckResult.TypeCheckFailure(
//        s"All search expressions must have the same data type as the first expression, but got ${searchTypes.map(_.dataType.catalogString).mkString(", ")}.")
//    }
//  }
//
//  override def eval(input: InternalRow): Any = {
//    val value = expression.eval(input)
//    val searchResultPairs = searchResults.grouped(2).toSeq
//    searchResultPairs.find(pair => pair.head.eval(input) == value) match {
//      case Some(pair) => pair.last.eval(input)
//      case None =>
//        if (searchResults.size % 2 == 1) {
//          // Return the default value
//          searchResults.last.eval(input)
//        } else {
//          null
//        }
//    }
//  }
//
//  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
//    val valueGen = expression.genCode(ctx)
//    val searchResultPairs = searchResults.grouped(2).toSeq
//    val resultVars = searchResultPairs.map(pair => pair.last.genCode(ctx))
//    val defaultVar = if (searchResults.size % 2 == 1) Some(searchResults.last.genCode(ctx)) else None
//
//    val cases = searchResultPairs.zipWithIndex.map { case (pair, index) =>
//      val searchGen = pair.head.genCode(ctx)
//      s"""
//         |${searchGen.code}
//         |if (!${searchGen.isNull} && ${valueGen.value}.equals(${searchGen.value})) {
//         |  ${resultVars(index).code}
//         |  ${ev.isNull} = ${resultVars(index).isNull};
//         |  ${ev.value} = ${resultVars(index).value};
//         |} else
//       """.stripMargin
//    }.mkString
//
//    val defaultCase = if (searchResults.size % 2 == 1) {
//      s"""
//         |{
//         |  ${defaultVar.get.code}
//         |  ${ev.isNull} = ${defaultVar.get.isNull};
//         |  ${ev.value} = ${defaultVar.get.value};
//         |}
//       """.stripMargin
//    } else {
//      s"${ev.isNull} = true;"
//    }
//
//    val code = code"""
//                     |${valueGen.code}
//                     |${ev.isNull} = ${valueGen.isNull};
//                     |${ev.value} = null;
//                     |$cases
//                     |  $defaultCase
//     """.stripMargin
//
//    ev.copy(code = code)
//  }
//
//  override def prettyName: String = "decode"
//
//  override protected def withNewChildrenInternal(newChildren: Seq[Expression]): Expression = {
//    val newExpression = newChildren.head
//    val newSearchResults = newChildren.tail
//    Decode(newExpression, newSearchResults)
//  }
//}
//
//object Decode {
//  val fd: FunctionDescription = (
//    new FunctionIdentifier("decode"),
//    ExpressionUtils.getExpressionInfo(classOf[Decode], "decode"),
//    (children: Seq[Expression]) => {
//      assert(children.size >= 3, "DECODE function requires at least 3 arguments")
//      Decode(children.head, children.tail)
//    }
//  )
//}

import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
import org.apache.spark.sql.catalyst.analysis.TypeCheckResult
import org.apache.spark.sql.catalyst.expressions.codegen.Block._
import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode}
import org.apache.spark.sql.catalyst.expressions.{Expression, ExpressionDescription}
import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
import org.apache.spark.sql.types.{DataType, NullType}

import scala.collection.mutable

/**
 * A native Spark expression that mimics Oracle's DECODE function.
 * It compares an expression to each search value and returns the corresponding result.
 *
 * If no match is found, the default value is returned if provided; otherwise, NULL is returned.
 */
@ExpressionDescription(
  usage = "_FUNC_(expr, search1, result1, ..., [default]) - Compares expr to each search value and returns the corresponding result.",
  examples = """
    Examples:
      > SELECT _FUNC_(1, 1, 'one', 2, 'two', 'default');
       'one'
      > SELECT _FUNC_(3, 1, 'one', 2, 'two', 'default');
       'default'
      > SELECT _FUNC_(3, 1, 'one', 2, 'two');
       null
  """,
  since = "0.1.0")
case class Decode(children: Seq[Expression]) extends Expression {

  private val expression = children.head
  private val searchResults = children.tail

  // Ensure there's an even number of searchResults (search and result pairs) or an odd number with the last being the default
  assert(searchResults.size % 2 == 0 || searchResults.size % 2 == 1, "Invalid number of arguments for DECODE function")

  // Determine the return type based on the result expressions
  override def dataType: DataType = {
    val resultTypes = searchResults.grouped(2).map(_.last).toSeq
    if (resultTypes.nonEmpty) {
      resultTypes.head.dataType
    } else {
      NullType
    }
  }

  // Nullable if any of the result expressions are nullable or if the default is nullable
  override def nullable: Boolean = {
    val resultExpressions = searchResults.grouped(2).map(_.last).toSeq
    resultExpressions.exists(_.nullable) || (searchResults.size % 2 == 1 && searchResults.last.nullable)
  }

  override def checkInputDataTypes(): TypeCheckResult = {
    // Check that all search expressions have the same data type as the first expression
    val firstType = expression.dataType
    val searchTypes = searchResults.grouped(2).map(_.head).toSeq
    if (searchTypes.forall(_.dataType == firstType)) {
      // Check that all result expressions have the same data type
      val resultTypes = searchResults.grouped(2).map(_.last).toSeq
      if (searchResults.size % 2 == 1) {
        // If there's a default value, include it in the result types
        if (resultTypes.forall(_.dataType == resultTypes.head.dataType)) {
          TypeCheckResult.TypeCheckSuccess
        } else {
          TypeCheckResult.TypeCheckFailure(
            s"All result expressions must have the same data type, but got ${resultTypes.map(_.dataType.catalogString).mkString(", ")}.")
        }
      } else {
        if (resultTypes.forall(_.dataType == resultTypes.head.dataType)) {
          TypeCheckResult.TypeCheckSuccess
        } else {
          TypeCheckResult.TypeCheckFailure(
            s"All result expressions must have the same data type, but got ${resultTypes.map(_.dataType.catalogString).mkString(", ")}.")
        }
      }
    } else {
      TypeCheckResult.TypeCheckFailure(
        s"All search expressions must have the same data type as the first expression, but got ${searchTypes.map(_.dataType.catalogString).mkString(", ")}.")
    }
  }

  override def eval(input: InternalRow): Any = {
    val value = expression.eval(input)
    val searchResultPairs = searchResults.grouped(2).toSeq
    searchResultPairs.find(pair => pair.head.eval(input) == value) match {
      case Some(pair) => pair.last.eval(input)
      case None =>
        if (searchResults.size % 2 == 1) {
          // Return the default value
          searchResults.last.eval(input)
        } else {
          null
        }
    }
  }

  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
    val valueGen = expression.genCode(ctx)
    val searchResultPairs = searchResults.grouped(2).toSeq
    val resultVars = searchResultPairs.map(pair => pair.last.genCode(ctx))
    val defaultVar = if (searchResults.size % 2 == 1) Some(searchResults.last.genCode(ctx)) else None

    val cases = searchResultPairs.zipWithIndex.map { case (pair, index) =>
      val searchGen = pair.head.genCode(ctx)
      s"""
         |${searchGen.code}
         |if (!${searchGen.isNull} && ${valueGen.value}.equals(${searchGen.value})) {
         |  ${resultVars(index).code}
         |  ${ev.isNull} = ${resultVars(index).isNull};
         |  ${ev.value} = ${resultVars(index).value};
         |} else
       """.stripMargin
    }.mkString

    val defaultCase = if (searchResults.size % 2 == 1) {
      s"""
         |{
         |  ${defaultVar.get.code}
         |  ${ev.isNull} = ${defaultVar.get.isNull};
         |  ${ev.value} = ${defaultVar.get.value};
         |}
       """.stripMargin
    } else {
      s"${ev.isNull} = true;"
    }

    val code = code"""
                     |${valueGen.code}
                     |${ev.isNull} = ${valueGen.isNull};
                     |${ev.value} = null;
                     |$cases
                     |  $defaultCase
     """.stripMargin

    ev.copy(code = code)
  }

  override def prettyName: String = "decode"

  override protected def withNewChildrenInternal(newChildren: IndexedSeq[Expression]): Expression = {
    copy(children = newChildren.toSeq)
  }

}

object Decode {
  val fd: FunctionDescription = (
    new FunctionIdentifier("decode"),
    ExpressionUtils.getExpressionInfo(classOf[Decode], "decode"),
    (children: Seq[Expression]) => Decode(children)
  )
}
