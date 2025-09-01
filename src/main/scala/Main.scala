import org.apache.spark.sql.SparkSession
import org.apache.spark.sql.catalyst.expressions.oraclesql.DateCompare
import org.apache.spark.sql.functions.expr



object Main {
  def main(args: Array[String]): Unit = {

    /*
    1. date compare, todate,
    2. iif
    3. decode

     */

    val spark = SparkSession.builder().master("local[*]").getOrCreate()
    spark.sparkContext.setLogLevel("ERROR")

    org.apache.sparcle.registerPostgresFunctions()
    val df = spark.sql("select age(timestamp '2025-08-27',  timestamp '1999-08-01') as ARUN_AGE")
    df.explain()
    df.show(false)

    val df1 = spark.sql("select date_compare(date '2025-08-27', date '1999-08-01')")
    df1.explain()
    df1.show(false)

    val exprDf = spark.sql("select iif(2=2, 'true', 'false') as expr_val")
    val exprDf1 = spark.sql("select iif(2=iif('A'='B', 2, 3), 'true', 'false') as expr_val")
    exprDf.show(false)
    exprDf1.show(false)

    val decodeDF = spark.sql("SELECT decode(3, 1, 'one', 2, 'two', 'default')")
    decodeDF.show(false)

    val isNullDF = spark.sql("SELECT isnull('arun') as isNUllFunc")
      //.withColumn("isNullFunc2", expr("SELECT isnull('hello')"))
    isNullDF.show(false)

    val sampleDf = spark.sql("Select 'arun' as name")
      .filter("isnull(name)")
    sampleDf.show()

    val ltrimDF = spark.sql("SELECT ltrim('xyxzyyy', 'xy')")
    ltrimDF.show(false)

    val rtrimDf = spark.sql("SELECT rtrim('xyxzyyy', 'y')")
    rtrimDf.show(false)

//    val sysDate = spark.sql("select sysdate() as systemDate")
//    sysDate.show(false)



  }
}

