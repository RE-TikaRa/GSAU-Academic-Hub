import 'dart:convert';

import 'package:shared_preferences/shared_preferences.dart';

/// 教务数据本地缓存。
///
/// 成绩/考试不敏感，用 shared_preferences 存 JSON 即可（cookie 才走
/// secure_storage）。每条缓存带抓取时间戳，断网时可读旧值、打开秒显。
class JwxtCache {
  /// 存一组模型（已 toJson 的 Map 列表）到 [key]，附当前时间戳。
  static Future<void> saveList(
      String key, List<Map<String, dynamic>> items) async {
    final sp = await SharedPreferences.getInstance();
    final payload = jsonEncode({
      'ts': DateTime.now().millisecondsSinceEpoch,
      'items': items,
    });
    await sp.setString(key, payload);
  }

  /// 读回缓存。无缓存返回 null；有则给出 items 与抓取时间。
  static Future<CachedList?> loadList(String key) async {
    final sp = await SharedPreferences.getInstance();
    final raw = sp.getString(key);
    if (raw == null) return null;
    final map = jsonDecode(raw) as Map<String, dynamic>;
    final items = (map['items'] as List)
        .map((e) => Map<String, dynamic>.from(e as Map))
        .toList();
    final ts = DateTime.fromMillisecondsSinceEpoch(map['ts'] as int);
    return CachedList(items: items, fetchedAt: ts);
  }

  static Future<void> clear() async {
    final sp = await SharedPreferences.getInstance();
    await sp.remove(keyGrades);
    await sp.remove(keyExams);
  }

  static const keyGrades = 'cache_grades';
  static const keyExams = 'cache_exams';
}

class CachedList {
  final List<Map<String, dynamic>> items;
  final DateTime fetchedAt;

  const CachedList({required this.items, required this.fetchedAt});
}
