import 'models.dart';

/// 一组成绩的统计结果：加权平均分、加权平均绩点、总学分、门数。
///
/// 加权平均分只统计数字型成绩（"优/良/合格"等等级词按用户口径不计入）；
/// 绩点用教务下发的原值，按学分加权，等级词课程若有绩点也一并参与。
class GradeStats {
  final double avgScore; // 加权平均分（仅数字成绩）
  final double avgGradePoint; // 加权平均绩点
  final double totalCredit; // 总学分（全部课程）
  final double scoredCredit; // 计入平均分的学分（仅数字成绩）
  final int courseCount; // 门数

  const GradeStats({
    required this.avgScore,
    required this.avgGradePoint,
    required this.totalCredit,
    required this.scoredCredit,
    required this.courseCount,
  });

  static GradeStats of(List<Grade> grades) {
    var scoreWeighted = 0.0, scoredCredit = 0.0;
    var gpWeighted = 0.0, gpCredit = 0.0;
    var totalCredit = 0.0;
    for (final g in grades) {
      totalCredit += g.credit;
      final num = g.numericScore;
      if (num != null) {
        scoreWeighted += num * g.credit;
        scoredCredit += g.credit;
      }
      if (g.gradePoint != null) {
        gpWeighted += g.gradePoint! * g.credit;
        gpCredit += g.credit;
      }
    }
    return GradeStats(
      avgScore: scoredCredit > 0 ? scoreWeighted / scoredCredit : 0,
      avgGradePoint: gpCredit > 0 ? gpWeighted / gpCredit : 0,
      totalCredit: totalCredit,
      scoredCredit: scoredCredit,
      courseCount: grades.length,
    );
  }
}

/// 一个学期的成绩分组。
class TermGrades {
  final String term; // 如 2025-2026-2
  final List<Grade> grades;
  final GradeStats stats;

  TermGrades(this.term, this.grades) : stats = GradeStats.of(grades);
}

/// 按学期分组，学期倒序（最新在前）；每组内保持原顺序。
List<TermGrades> groupByTerm(List<Grade> grades) {
  final byTerm = <String, List<Grade>>{};
  for (final g in grades) {
    byTerm.putIfAbsent(g.term, () => []).add(g);
  }
  final terms = byTerm.keys.toList()..sort((a, b) => b.compareTo(a));
  return [for (final t in terms) TermGrades(t, byTerm[t]!)];
}
