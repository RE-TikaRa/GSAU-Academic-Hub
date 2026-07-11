import 'package:flutter_test/flutter_test.dart';
import 'package:gsau_tool/jwxt/models.dart';
import 'package:gsau_tool/jwxt/stats.dart';

Grade g(String term, String name, double credit, String score, double? gp) =>
    Grade(
      term: term,
      courseName: name,
      courseId: '',
      credit: credit,
      score: score,
      gradePoint: gp,
      courseType: '必修',
      examType: '考试',
    );

void main() {
  test('加权平均分只算数字成绩，等级词不计入', () {
    final list = [
      g('2025-2026-2', '英语', 3, '90', 4.0),
      g('2025-2026-2', '金工实习', 2, '优', 5.0), // 等级词
    ];
    final s = GradeStats.of(list);
    // 均分只用英语：90；金工实习不计入均分
    expect(s.avgScore, closeTo(90.0, 0.001));
    expect(s.scoredCredit, 3);
    // 总学分含全部
    expect(s.totalCredit, 5);
    expect(s.courseCount, 2);
  });

  test('加权平均绩点按学分加权，含等级词课的绩点', () {
    final list = [
      g('2025-2026-2', '英语', 3, '90', 4.0),
      g('2025-2026-2', '金工实习', 2, '优', 5.0),
    ];
    final s = GradeStats.of(list);
    // (4.0*3 + 5.0*2) / (3+2) = 22/5 = 4.4
    expect(s.avgGradePoint, closeTo(4.4, 0.001));
  });

  test('无绩点的课不参与绩点加权', () {
    final list = [
      g('2025-2026-2', '英语', 3, '90', 4.0),
      g('2025-2026-2', '体育', 1, '85', null), // 无绩点
    ];
    final s = GradeStats.of(list);
    // 绩点只用英语：4.0
    expect(s.avgGradePoint, closeTo(4.0, 0.001));
    // 均分含体育：(90*3+85*1)/4 = 88.75
    expect(s.avgScore, closeTo(88.75, 0.001));
  });

  test('按学期分组，学期倒序', () {
    final list = [
      g('2024-2025-1', 'A', 2, '80', 3.0),
      g('2025-2026-2', 'B', 3, '90', 4.0),
      g('2024-2025-1', 'C', 1, '70', 2.0),
    ];
    final terms = groupByTerm(list);
    expect(terms.length, 2);
    expect(terms.first.term, '2025-2026-2'); // 最新在前
    expect(terms.last.term, '2024-2025-1');
    expect(terms.last.grades.length, 2); // A、C
  });
}
