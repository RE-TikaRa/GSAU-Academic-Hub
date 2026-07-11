import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:remixicon/remixicon.dart';

import '../../core/http_client.dart';
import '../../core/session.dart';
import '../../core/settings.dart';
import '../../jwxt/api.dart';
import '../../jwxt/models.dart';
import 'schedule_grid.dart';

/// 课表页：周视图网格 + 周次切换 + 开学日设置。
///
/// 教务课表接口不含"今天第几周"，开学日由用户手动设，存本地据此定位当前周。
class SchedulePage extends StatefulWidget {
  const SchedulePage({super.key});

  @override
  State<SchedulePage> createState() => _SchedulePageState();
}

class _SchedulePageState extends State<SchedulePage> {
  late final JwxtApi _api;
  List<Course>? _courses;
  String? _error;
  DateTime? _termStart;
  int _week = 1; // 当前查看的周次
  int _maxWeek = 20;

  @override
  void initState() {
    super.initState();
    _api = JwxtApi(JwxtHttpClient(context.read<Session>()));
    _init();
  }

  Future<void> _init() async {
    _termStart = await AppSettings.termStart();
    if (_termStart != null) {
      final w = AppSettings.weekOf(_termStart!, DateTime.now());
      if (w != null) _week = w.clamp(1, _maxWeek);
    }
    await _load();
  }

  Future<void> _load() async {
    setState(() {
      _error = null;
      _courses = null;
    });
    try {
      final list = await _api.schedule();
      if (!mounted) return;
      var maxW = 1;
      for (final c in list) {
        for (final w in c.weeks) {
          if (w > maxW) maxW = w;
        }
      }
      setState(() {
        _courses = list;
        _maxWeek = maxW < 1 ? 20 : maxW;
        _week = _week.clamp(1, _maxWeek);
      });
    } catch (e) {
      if (!mounted) return;
      setState(() => _error = '$e');
    }
  }

  Future<void> _pickTermStart() async {
    final now = DateTime.now();
    final picked = await showDatePicker(
      context: context,
      initialDate: _termStart ?? now,
      firstDate: DateTime(now.year - 1),
      lastDate: DateTime(now.year + 1),
      helpText: '选择本学期开学第一周的周一',
    );
    if (picked == null) return;
    await AppSettings.setTermStart(picked);
    _termStart = picked;
    final w = AppSettings.weekOf(picked, DateTime.now());
    if (w != null && mounted) {
      setState(() => _week = w.clamp(1, _maxWeek));
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text('课表 · 第$_week周'),
        actions: [
          IconButton(
            icon: const Icon(Remix.calendar_event_line),
            tooltip: '设开学日',
            onPressed: _pickTermStart,
          ),
          IconButton(icon: const Icon(Remix.refresh_line), onPressed: _load),
        ],
      ),
      body: _buildBody(),
      bottomNavigationBar: _courses == null ? null : _weekBar(),
    );
  }

  Widget _buildBody() {
    if (_error != null) {
      return _ErrorView(message: _error!, onRetry: _load);
    }
    final courses = _courses;
    if (courses == null) {
      return const Center(child: CircularProgressIndicator());
    }
    final ofWeek = courses.where((c) => c.inWeek(_week)).toList();
    return ScheduleGrid(courses: ofWeek);
  }

  Widget _weekBar() {
    return SafeArea(
      child: Container(
        height: 52,
        padding: const EdgeInsets.symmetric(horizontal: 8),
        child: Row(
          children: [
            IconButton(
              icon: const Icon(Remix.arrow_left_s_line),
              onPressed: _week > 1 ? () => setState(() => _week--) : null,
            ),
            Expanded(
              child: ListView.builder(
                scrollDirection: Axis.horizontal,
                itemCount: _maxWeek,
                itemBuilder: (_, i) {
                  final w = i + 1;
                  final sel = w == _week;
                  return GestureDetector(
                    onTap: () => setState(() => _week = w),
                    child: Container(
                      width: 44,
                      alignment: Alignment.center,
                      margin: const EdgeInsets.symmetric(horizontal: 2, vertical: 8),
                      decoration: BoxDecoration(
                        color: sel
                            ? Theme.of(context).colorScheme.primary
                            : Colors.transparent,
                        borderRadius: BorderRadius.circular(8),
                      ),
                      child: Text('$w',
                          style: TextStyle(
                              color: sel ? Colors.white : Colors.grey[700],
                              fontWeight:
                                  sel ? FontWeight.bold : FontWeight.normal)),
                    ),
                  );
                },
              ),
            ),
            IconButton(
              icon: const Icon(Remix.arrow_right_s_line),
              onPressed:
                  _week < _maxWeek ? () => setState(() => _week++) : null,
            ),
          ],
        ),
      ),
    );
  }
}

class _ErrorView extends StatelessWidget {
  final String message;
  final VoidCallback onRetry;
  const _ErrorView({required this.message, required this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          Icon(Remix.error_warning_line, size: 48, color: Colors.grey[400]),
          const SizedBox(height: 12),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 32),
            child: Text('抓取失败：$message',
                textAlign: TextAlign.center,
                style: TextStyle(color: Colors.grey[600])),
          ),
          const SizedBox(height: 16),
          FilledButton.tonal(onPressed: onRetry, child: const Text('重试')),
        ],
      ),
    );
  }
}
