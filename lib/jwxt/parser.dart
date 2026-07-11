import 'package:html/dom.dart';
import 'package:html/parser.dart' show parse;

import 'models.dart';

/// 把强智教务返回的 HTML 页面解析成模型。
///
/// 三张表都基于 `table#dataList`（成绩/考试）或课表网格（div.kbcontent）。
class JwxtParser {
  /// 成绩列表：table#dataList，列序
  /// 序号 开课学期 课程编号 课程名称 成绩 通选课类别 学分 总学时 绩点 考核方式 课程属性 课程性质
  static List<Grade> grades(String html) {
    final doc = parse(html);
    final rows = doc.querySelectorAll('#dataList tr');
    final out = <Grade>[];
    for (final tr in rows) {
      final tds = tr.querySelectorAll('td');
      if (tds.length < 12) continue; // 跳过表头行（只有 th）
      out.add(Grade(
        term: _text(tds[1]),
        courseId: _text(tds[2]),
        courseName: _text(tds[3]),
        score: _text(tds[4]),
        credit: double.tryParse(_text(tds[6])) ?? 0,
        gradePoint: double.tryParse(_text(tds[8])),
        examType: _text(tds[9]),
        courseType: _text(tds[11]),
      ));
    }
    return out;
  }

  /// 考试安排：table#dataList，列序
  /// 序号 考试场次 课程编号 课程名称 考试时间 考场 座位号 准考证号 操作
  /// 教务的"考试场次"是全校排考批次（跳号），不取；页面按考试顺序自编号。
  static List<Exam> exams(String html) {
    final doc = parse(html);
    final rows = doc.querySelectorAll('#dataList tr');
    final out = <Exam>[];
    for (final tr in rows) {
      final tds = tr.querySelectorAll('td');
      if (tds.length < 8) continue;
      out.add(Exam(
        courseName: _text(tds[3]),
        time: _text(tds[4]),
        location: _text(tds[5]),
        seat: _text(tds[6]),
      ));
    }
    return out;
  }

  /// 课表：5 大节 × 7 天网格。每格有简版 div.kbcontent1 和
  /// 含老师的完整版 div.kbcontent（默认隐藏），取完整版。
  /// div id 形如 `HASH-周几-序号`，周几取 1-7；大节按所在行序定位。
  static List<Course> schedule(String html) {
    final doc = parse(html);
    final out = <Course>[];
    final rows = doc.querySelectorAll('tr');
    var section = 0; // 已遇到的大节计数（第一大节=1）
    for (final tr in rows) {
      final cells = tr.querySelectorAll('div.kbcontent');
      if (cells.isEmpty) continue; // 表头/集中实践备注行没有课程格
      section++;
      final start = section * 2 - 1;
      final end = section * 2;
      for (final div in cells) {
        final course = _parseCell(div, start, end);
        if (course != null) out.add(course);
      }
    }
    return out;
  }

  static Course? _parseCell(Element div, int start, int end) {
    final id = div.id; // HASH-周几-序号
    final parts = id.split('-');
    if (parts.length < 2) return null;
    final weekday = int.tryParse(parts[parts.length - 2]) ?? 0;
    if (weekday < 1 || weekday > 7) return null;

    // 课程名是首个非空文本节点；老师/周次/教室在带 title 的 font 里
    final name = _firstText(div);
    if (name.isEmpty) return null;
    String teacher = '';
    String room = '';
    String weekStr = '';
    for (final font in div.querySelectorAll('font')) {
      final title = font.attributes['title'] ?? '';
      final val = font.text.trim();
      if (title.contains('老师') || title.contains('教师')) {
        teacher = val;
      } else if (title.contains('教室')) {
        room = val;
      } else if (title.contains('周次')) {
        weekStr = val;
      }
    }
    return Course(
      name: name,
      teacher: teacher,
      room: room,
      weekday: weekday,
      startSection: start,
      endSection: end,
      weeks: _parseWeeks(weekStr),
    );
  }

  /// 解析周次字符串：`1-16(周)`=全周，`1-12(双周)/(双)`=偶，
  /// `1-8(单周)/(单)`=奇；逗号分隔多段。
  static Set<int> _parseWeeks(String s) {
    final weeks = <int>{};
    for (final seg in s.split(',')) {
      final m = RegExp(r'(\d+)-(\d+)').firstMatch(seg);
      if (m == null) {
        final single = RegExp(r'(\d+)').firstMatch(seg);
        if (single != null) weeks.add(int.parse(single.group(1)!));
        continue;
      }
      final a = int.parse(m.group(1)!);
      final b = int.parse(m.group(2)!);
      final odd = seg.contains('单');
      final even = seg.contains('双');
      for (var w = a; w <= b; w++) {
        if (odd && w.isEven) continue;
        if (even && w.isOdd) continue;
        weeks.add(w);
      }
    }
    return weeks;
  }

  /// div 里第一个 <br/> 之前的文本，即课程名
  static String _firstText(Element div) {
    for (final node in div.nodes) {
      if (node.nodeType == Node.TEXT_NODE) {
        final t = node.text?.trim() ?? '';
        if (t.isNotEmpty) return t;
      }
      if (node is Element && node.localName == 'br') break;
    }
    return '';
  }

  static String _text(Element e) => e.text.trim();
}
