import 'dart:convert';

import '../core/cache.dart';
import '../core/http_client.dart';
import 'models.dart';
import 'parser.dart';

/// 教务数据接口：带 cookie 的 HTTP 请求 + HTML 解析成模型。
///
/// 接口都是强智 `/jsxsd/` 前缀，响应为 UTF-8 的 HTML 页面。
/// 成绩/考试抓取成功后写本地缓存，断网时可回退到缓存。
class JwxtApi {
  final JwxtHttpClient _client;

  JwxtApi(this._client);

  /// 成绩查询。[term] 学期如 `2025-2026-2`；留空查全部。抓到后写缓存。
  Future<List<Grade>> grades({String term = ''}) async {
    final resp = await _client.get(
      '/jsxsd/kscj/cjcx_list',
      query: {'kksj': term},
      headers: {'Referer': 'http://jwgl.gsau.edu.cn/jsxsd/kscj/cjcx_frm'},
    );
    final list = JwxtParser.grades(_decode(resp.data));
    await JwxtCache.saveList(
        JwxtCache.keyGrades, list.map((g) => g.toJson()).toList());
    return list;
  }

  /// 考试安排。[term] 学年学期如 `2025-2026-2`。抓到后写缓存。
  Future<List<Exam>> exams({required String term}) async {
    final resp = await _client.post(
      '/jsxsd/xsks/xsksap_list',
      data: 'xqlbmc=&xnxqid=$term&xqlb=',
      headers: {
        'Referer': 'http://jwgl.gsau.edu.cn/jsxsd/xsks/xsksap_query',
        'Content-Type': 'application/x-www-form-urlencoded',
      },
    );
    final list = JwxtParser.exams(_decode(resp.data));
    await JwxtCache.saveList(
        JwxtCache.keyExams, list.map((e) => e.toJson()).toList());
    return list;
  }

  /// 读成绩缓存（断网回退）。无缓存返回 null。
  Future<List<Grade>?> cachedGrades() async {
    final c = await JwxtCache.loadList(JwxtCache.keyGrades);
    return c?.items.map(Grade.fromJson).toList();
  }

  /// 读考试缓存（断网回退）。无缓存返回 null。
  Future<List<Exam>?> cachedExams() async {
    final c = await JwxtCache.loadList(JwxtCache.keyExams);
    return c?.items.map(Exam.fromJson).toList();
  }

  /// 我的课表（当前学期）。
  Future<List<Course>> schedule() async {
    final resp = await _client.get('/jsxsd/xskb/xskb_list.do');
    return JwxtParser.schedule(_decode(resp.data));
  }

  String _decode(List<int>? bytes) {
    if (bytes == null || bytes.isEmpty) return '';
    return utf8.decode(bytes, allowMalformed: true);
  }
}
