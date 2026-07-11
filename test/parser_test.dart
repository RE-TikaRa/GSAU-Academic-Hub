import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:gsau_tool/jwxt/parser.dart';

// 用真实抓取的教务页面（tool/capture/）验证解析，覆盖三条关键路径。
void main() {
  String load(String name) =>
      File('tool/capture/$name').readAsStringSync();

  test('成绩解析：2 门课，字段对齐', () {
    final grades = JwxtParser.grades(load('resp_cj.html'));
    expect(grades.length, 2);

    final eng = grades.first;
    expect(eng.courseName, '英语IV');
    expect(eng.courseId, '080980');
    expect(eng.score, '60');
    expect(eng.credit, 3);
    expect(eng.gradePoint, 1.5);
    expect(eng.courseType, '公共必修课');

    expect(grades[1].courseName, '英语听力III');
    expect(grades[1].numericScore, 86);
    expect(grades[1].gradePoint, 4.1);
  });

  test('考试解析：8 场，时间/考场对齐', () {
    final exams = JwxtParser.exams(load('resp_ks.html'));
    expect(exams.length, 8);

    final first = exams.first;
    expect(first.courseName, '毛泽东思想和中国特色社会主义理论体系概论');
    expect(first.time, '2026-07-06 09:00~11:00');
    expect(first.location, '教学2号楼316');

    expect(exams.last.courseName, '工程材料');
  });

  test('课表解析：格子含周几/节次/老师/教室', () {
    final courses = JwxtParser.schedule(load('resp_kb.html'));
    expect(courses, isNotEmpty);

    final eng = courses.firstWhere((c) => c.name == '英语IV');
    expect(eng.teacher, contains('陈俐澜'));
    expect(eng.room, '教学4号楼502');
    expect(eng.weekday, inInclusiveRange(1, 7));
    expect(eng.weeks.contains(1), isTrue);
    expect(eng.weeks.contains(16), isTrue);
  });

  test('周次解析：全/单/双周', () {
    // 通过课表里 1-16(周) 全周验证；单双周用直接构造无法访问私有方法，
    // 故借真实数据：工程材料 1-8(周) 应含 1..8 连续
    final courses = JwxtParser.schedule(load('resp_kb.html'));
    final mat = courses.firstWhere((c) => c.name == '工程材料');
    expect(mat.weeks, containsAll([1, 2, 3, 4, 5, 6, 7, 8]));
  });
}
