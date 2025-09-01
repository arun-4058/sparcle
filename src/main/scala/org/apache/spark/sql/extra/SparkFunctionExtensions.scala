package org.apache.spark.sql.extra

import org.apache.spark.sql.catalyst.expressions.debug.{StageAttemptNumber, StageId, StageIdWithRetry, TaskAttemptId, TaskAttemptNumber, TaskMetricsResultSize}
import org.apache.spark.sql.{SparkSessionExtensions, SparkSessionExtensionsProvider}

class SparkFunctionExtensions extends SparkSessionExtensionsProvider {
  override def apply(v1: SparkSessionExtensions): Unit = {
    v1.injectFunction(StageId.fd)
    v1.injectFunction(StageIdWithRetry.fd)
    v1.injectFunction(StageAttemptNumber.fd)
    v1.injectFunction(TaskAttemptId.fd)
    v1.injectFunction(TaskAttemptNumber.fd)
    v1.injectFunction(TaskMetricsResultSize.fd)
  }
}