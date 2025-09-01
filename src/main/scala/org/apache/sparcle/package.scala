package org.apache

import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.catalyst.expressions.ansi.RegrCount
import org.apache.spark.sql.catalyst.expressions.oraclesql.{Age, ArrayAppend, ArrayLength, DateCompare, Iif, IntervalJustifyLike, IsNull, LTrim, RTrim, Scale, SplitPart, StringToArray, UnNest}
import org.apache.spark.sql.extra.FunctionDescription

package object sparcle {

  private def registerFunction(function: FunctionDescription): Unit = {
    SparkSession.active.sessionState
      .functionRegistry
      .registerFunction(function._1, function._2, function._3)
  }

  def registerPostgresFunctions(): Unit = {
    registerFunction(Age.fd)
    registerFunction(ArrayAppend.fd)
    registerFunction(ArrayLength.fd)
    registerFunction(IntervalJustifyLike.justifyDays)
    registerFunction(IntervalJustifyLike.justifyHours)
    registerFunction(IntervalJustifyLike.justifyInterval)

    registerFunction(DateCompare.fd)
    registerFunction(Iif.fd)
//    registerFunction(Sysdate.fd)
    registerFunction(LTrim.fd)
    registerFunction(RTrim.fd)
    registerFunction(IsNull.fd)





    registerFunction(Scale.fd)
    registerFunction(SplitPart.fd)
    registerFunction(StringToArray.fd)

    registerFunction(UnNest.fd)

    registerFunction(RegrCount.fd)
  }

}
