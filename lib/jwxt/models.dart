/// 一门课程的成绩记录
class Grade {
  final String term; // 学年学期，如 2024-2025-1
  final String courseName;
  final String courseId;
  final double credit; // 学分
  final String score; // 成绩，可能是数字也可能是"优/良/合格"
  final double? gradePoint; // 绩点
  final String courseType; // 课程性质（必修/选修等）
  final String examType; // 考试性质（正常考试/补考等）

  const Grade({
    required this.term,
    required this.courseName,
    required this.courseId,
    required this.credit,
    required this.score,
    this.gradePoint,
    required this.courseType,
    required this.examType,
  });

  /// 成绩是否为数字型（用于统计加权平均）
  double? get numericScore => double.tryParse(score);

  Map<String, dynamic> toJson() => {
        'term': term,
        'courseName': courseName,
        'courseId': courseId,
        'credit': credit,
        'score': score,
        'gradePoint': gradePoint,
        'courseType': courseType,
        'examType': examType,
      };

  factory Grade.fromJson(Map<String, dynamic> j) => Grade(
        term: j['term'] as String,
        courseName: j['courseName'] as String,
        courseId: j['courseId'] as String,
        credit: (j['credit'] as num).toDouble(),
        score: j['score'] as String,
        gradePoint: (j['gradePoint'] as num?)?.toDouble(),
        courseType: j['courseType'] as String,
        examType: j['examType'] as String,
      );
}

/// 课表中的一节课
class Course {
  final String name;
  final String teacher;
  final String room;
  final int weekday; // 1-7，周一到周日
  final int startSection; // 起始节次
  final int endSection; // 结束节次
  final Set<int> weeks; // 上课周次集合

  const Course({
    required this.name,
    required this.teacher,
    required this.room,
    required this.weekday,
    required this.startSection,
    required this.endSection,
    required this.weeks,
  });

  bool inWeek(int week) => weeks.contains(week);
}

/// 一场考试的安排
class Exam {
  final String courseName;
  final String time; // 考试时间
  final String location; // 考场
  final String seat; // 座位号

  const Exam({
    required this.courseName,
    required this.time,
    required this.location,
    required this.seat,
  });

  Map<String, dynamic> toJson() => {
        'courseName': courseName,
        'time': time,
        'location': location,
        'seat': seat,
      };

  factory Exam.fromJson(Map<String, dynamic> j) => Exam(
        courseName: j['courseName'] as String,
        time: j['time'] as String,
        location: j['location'] as String,
        seat: j['seat'] as String,
      );
}
