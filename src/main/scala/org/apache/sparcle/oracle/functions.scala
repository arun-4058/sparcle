package org.apache.sparcle.oracle

import org.apache.spark.sql.Column
import org.apache.spark.sql.catalyst.expressions.aggregate.{AggregateFunction, RegrCount}

import java.util.Date

object functions {

  // scalastyle:on

  private def withAggregateFunction(
                                     func: AggregateFunction,
                                     isDistinct: Boolean = false): Column = {
    new Column(func.toAggregateExpression(isDistinct))
  }

  /**
   * Returns the count of all rows in an expression pair.
   * The function eliminates expression pairs where either expression in the pair is NULL.
   * If no rows remain, the function returns 0.
   *
   * @group agg_funcs
   * @since 0.2.0
   */
  def regr_count(y: Column, x: Column): Column = withAggregateFunction {
    RegrCount(y.expr, x.expr)
  }

  /**
   * Returns the count of all rows in an expression pair.
   * The function eliminates expression pairs where either expression in the pair is NULL.
   * If no rows remain, the function returns 0.
   *
   * @group agg_funcs
   * @since 0.2.0
   */
  def regr_count(y: String, x: String): Column = {
    regr_count(new Column(y), new Column(x))
  }

}
