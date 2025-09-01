//package org.apache.spark.sql.catalyst.expressions.oraclesql
//
//import org.apache.spark.sql.catalyst.expressions.codegen.{CodegenContext, ExprCode, FalseLiteral}
//import org.apache.spark.sql.catalyst.expressions._
//import org.apache.spark.sql.catalyst.{FunctionIdentifier, InternalRow}
//import org.apache.spark.sql.extra.{ExpressionUtils, FunctionDescription}
//import org.apache.spark.sql.types._
//import org.apache.spark.sql.catalyst.expressions.codegen.Block._
//import org.apache.spark.unsafe.types.UTF8String
//
//@ExpressionDescription(
//  usage = "_FUNC_() - Returns the current system date and time as a Timestamp.",
//  examples = """
//    Examples:
//      > SELECT _FUNC_();
//      2025-09-01 11:29:00.123
//  """,
//  since = "3.5.2")
//case class Sysdate() extends LeafExpression with Nondeterministic {
//
//  override def dataType: DataType = TimestampType
//
//  override def nullable: Boolean = false
//
//  override def toString: String = s"SYSDATE()"
//
//  override def prettyName: String = "sysdate"
//
//  // Since SYSDATE returns the current time, its value can change.
//  override val deterministic: Boolean = false
//
//  override protected def withNewChildrenInternal(newChildren: IndexedSeq[Expression]): Expression = {
//    copy()
//  }
//
//  // Interpreted mode evaluation
//  override def eval(input: InternalRow): Any = {
//    System.currentTimeMillis() * 1000L
//  }
//
//  // Code-generated mode evaluation for performance
//  override def doGenCode(ctx: CodegenContext, ev: ExprCode): ExprCode = {
//    val currentMillis = classOf[java.lang.System].getName + ".currentTimeMillis()"
//    val body =
//      s"""
//        ${ev.value} = ${currentMillis} * 1000L;
//      """
//    ev.copy(code = code"$body", isNull = FalseLiteral)
//  }
//}
//
//object Sysdate {
//  val fd: FunctionDescription = (
//    new FunctionIdentifier("sysdate"),
//    ExpressionUtils.getExpressionInfo(classOf[Sysdate], "sysdate"),
//    (children: Seq[Expression]) => Sysdate()
//  )
//}