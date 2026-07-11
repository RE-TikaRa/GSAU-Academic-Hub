import 'package:flutter/material.dart';

import '../../jwxt/models.dart';

/// 课表周视图网格：左侧节次栏 + 顶部星期栏 + 课程格。
///
/// 10 节（5 大节×2），周一到周日 7 列。课程按起止节次跨行摆放，
/// 同名课取同一固定色。点击格子弹课程详情。
class ScheduleGrid extends StatelessWidget {
  final List<Course> courses;
  const ScheduleGrid({super.key, required this.courses});

  static const _sections = 10;
  static const _weekdays = ['一', '二', '三', '四', '五', '六', '日'];
  static const _rowHeight = 60.0;
  static const _timeColWidth = 28.0;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        _weekHeader(),
        Expanded(
          child: SingleChildScrollView(
            child: SizedBox(
              height: _rowHeight * _sections,
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  _timeColumn(),
                  for (var d = 1; d <= 7; d++)
                    Expanded(child: _dayColumn(context, d)),
                ],
              ),
            ),
          ),
        ),
      ],
    );
  }

  Widget _weekHeader() {
    return Container(
      color: Colors.grey[50],
      child: Row(
        children: [
          const SizedBox(width: _timeColWidth),
          for (final w in _weekdays)
            Expanded(
              child: Padding(
                padding: const EdgeInsets.symmetric(vertical: 8),
                child: Text('周$w',
                    textAlign: TextAlign.center,
                    style: const TextStyle(
                        fontSize: 13, fontWeight: FontWeight.bold)),
              ),
            ),
        ],
      ),
    );
  }

  Widget _timeColumn() {
    return SizedBox(
      width: _timeColWidth,
      child: Column(
        children: [
          for (var s = 1; s <= _sections; s++)
            SizedBox(
              height: _rowHeight,
              child: Center(
                child: Text('$s',
                    style: TextStyle(fontSize: 12, color: Colors.grey[500])),
              ),
            ),
        ],
      ),
    );
  }

  Widget _dayColumn(BuildContext context, int weekday) {
    final dayCourses = courses.where((c) => c.weekday == weekday).toList()
      ..sort((a, b) => a.startSection.compareTo(b.startSection));
    return Stack(
      children: [
        // 底格线
        Column(
          children: [
            for (var s = 0; s < _sections; s++)
              Container(
                height: _rowHeight,
                decoration: BoxDecoration(
                  border: Border(
                    bottom: BorderSide(color: Colors.grey[200]!, width: 0.5),
                    right: BorderSide(color: Colors.grey[200]!, width: 0.5),
                  ),
                ),
              ),
          ],
        ),
        // 课程卡
        for (final c in dayCourses) _courseCell(context, c),
      ],
    );
  }

  Widget _courseCell(BuildContext context, Course c) {
    final top = (c.startSection - 1) * _rowHeight;
    final span = (c.endSection - c.startSection + 1).clamp(1, _sections);
    final color = _colorOf(c.name);
    return Positioned(
      top: top,
      left: 1,
      right: 1,
      height: span * _rowHeight - 2,
      child: GestureDetector(
        onTap: () => _showDetail(context, c),
        child: Container(
          padding: const EdgeInsets.all(3),
          decoration: BoxDecoration(
            color: color.withValues(alpha: 0.85),
            borderRadius: BorderRadius.circular(6),
          ),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(c.name,
                  maxLines: 3,
                  overflow: TextOverflow.ellipsis,
                  style: const TextStyle(
                      fontSize: 11,
                      color: Colors.white,
                      fontWeight: FontWeight.w600,
                      height: 1.15)),
              if (c.room.isNotEmpty)
                Padding(
                  padding: const EdgeInsets.only(top: 2),
                  child: Text(c.room,
                      maxLines: 2,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(fontSize: 10, color: Colors.white70)),
                ),
            ],
          ),
        ),
      ),
    );
  }

  void _showDetail(BuildContext context, Course c) {
    showModalBottomSheet(
      context: context,
      builder: (_) => Padding(
        padding: const EdgeInsets.all(20),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(c.name,
                style: const TextStyle(
                    fontSize: 18, fontWeight: FontWeight.bold)),
            const SizedBox(height: 12),
            _detailRow('教师', c.teacher),
            _detailRow('教室', c.room),
            _detailRow('节次', '第${c.startSection}-${c.endSection}节'),
            _detailRow('周次', _weeksLabel(c.weeks)),
          ],
        ),
      ),
    );
  }

  Widget _detailRow(String label, String value) {
    if (value.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
              width: 48,
              child: Text(label, style: TextStyle(color: Colors.grey[600]))),
          Expanded(child: Text(value)),
        ],
      ),
    );
  }

  /// 周次集合压成可读区间，如 {1,2,3,5,7,9} -> "1-3, 5, 7, 9"。
  static String _weeksLabel(Set<int> weeks) {
    if (weeks.isEmpty) return '';
    final sorted = weeks.toList()..sort();
    final parts = <String>[];
    var start = sorted.first, prev = sorted.first;
    for (var i = 1; i < sorted.length; i++) {
      if (sorted[i] == prev + 1) {
        prev = sorted[i];
      } else {
        parts.add(start == prev ? '$start' : '$start-$prev');
        start = prev = sorted[i];
      }
    }
    parts.add(start == prev ? '$start' : '$start-$prev');
    return '${parts.join(", ")} 周';
  }

  /// 同名课固定同色：按课名哈希从调色板取色。
  static Color _colorOf(String name) {
    const palette = [
      Color(0xFF5C6BC0), Color(0xFF26A69A), Color(0xFFEF5350),
      Color(0xFF66BB6A), Color(0xFFFFA726), Color(0xFF42A5F5),
      Color(0xFFAB47BC), Color(0xFF78909C), Color(0xFFEC407A),
      Color(0xFF9CCC65),
    ];
    var hash = 0;
    for (final r in name.runes) {
      hash = (hash * 31 + r) & 0x7fffffff;
    }
    return palette[hash % palette.length];
  }
}
