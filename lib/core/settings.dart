import 'package:shared_preferences/shared_preferences.dart';

/// 本地设置：目前存学期开学日，用于课表推算当前第几周。
///
/// 教务课表接口只给课程与周次，不含"今天是第几周"，开学日由用户手动设。
class AppSettings {
  static const _keyTermStart = 'term_start_date';

  /// 读开学日（本地时间零点）。未设过返回 null。
  static Future<DateTime?> termStart() async {
    final sp = await SharedPreferences.getInstance();
    final ms = sp.getInt(_keyTermStart);
    return ms == null ? null : DateTime.fromMillisecondsSinceEpoch(ms);
  }

  /// 存开学日，归一化到当天零点。
  static Future<void> setTermStart(DateTime day) async {
    final sp = await SharedPreferences.getInstance();
    final d = DateTime(day.year, day.month, day.day);
    await sp.setInt(_keyTermStart, d.millisecondsSinceEpoch);
  }

  /// 依开学日推算某天属于第几教学周（第一周=1）。开学日未设返回 null。
  static int? weekOf(DateTime start, DateTime day) {
    final s = DateTime(start.year, start.month, start.day);
    final d = DateTime(day.year, day.month, day.day);
    final diff = d.difference(s).inDays;
    if (diff < 0) return null;
    return diff ~/ 7 + 1;
  }
}
