package com.tika.acadhub.jwxt

import org.json.JSONObject

/**
 * 把学工系统（xgfw）返回的 JSON 解析成模型。
 * 排名接口返回 {returnCode, description, data:[每学期一项]}。
 */
object XgfwParser {

    /** 学业排名：data 数组每项一学期，字段全大写拼音缩写。 */
    fun rankings(json: String): List<Ranking> {
        val arr = JSONObject(json).optJSONArray("data") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Ranking(
                year = o.optString("XN"),
                yearDisplay = o.optString("XN_DISPLAY"),
                term = o.optString("XQ"),
                termDisplay = o.optString("XQ_DISPLAY"),
                gradeLabel = o.optString("CJNJ"),
                majorRank = o.optInt("ZYPM"),
                majorTotal = o.optInt("ZYZRS"),
                classRank = o.optInt("BJPM"),
                classTotal = o.optInt("BJRS"),
            )
        }
    }
}
