package org.apache.spark.sql.extra

import org.apache.spark.sql.catalyst.expressions.{ExpressionDescription, ExpressionInfo}

object ExpressionUtils {

  def getExpressionInfo[T](exprClz: Class[T], name: String): ExpressionInfo = {
    val ed = exprClz.getAnnotation(classOf[ExpressionDescription])

    if (ed != null) {
      new ExpressionInfo(
        exprClz.getCanonicalName,
        "",
        name,
        ed.usage(),
        ed.arguments(),
        ed.examples(),
        ed.note(),
        "array_funcs", // meaningless
        ed.since(),
        ed.deprecated(),
        "built-in") // meaningless
    } else {
      new ExpressionInfo(
        exprClz.getSimpleName,
        "",
        name)
    }
  }

}
