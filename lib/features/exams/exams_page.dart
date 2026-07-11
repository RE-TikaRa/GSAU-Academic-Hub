import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:remixicon/remixicon.dart';

import '../../core/http_client.dart';
import '../../core/session.dart';
import '../../jwxt/api.dart';
import '../../jwxt/models.dart';

/// 考试安排页：列出本学期考试的课程、时间、考场、座位。
///
/// 学期硬取当前 `2025-2026-2`（教务考试接口按学期查）；抓取失败回退缓存。
class ExamsPage extends StatefulWidget {
  const ExamsPage({super.key});

  @override
  State<ExamsPage> createState() => _ExamsPageState();
}

class _ExamsPageState extends State<ExamsPage> {
  static const _term = '2025-2026-2';

  late final JwxtApi _api;
  List<Exam>? _exams;
  String? _error;
  bool _fromCache = false;

  @override
  void initState() {
    super.initState();
    _api = JwxtApi(JwxtHttpClient(context.read<Session>()));
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _error = null;
      _exams = null;
    });
    try {
      final list = await _api.exams(term: _term);
      if (!mounted) return;
      setState(() {
        _exams = list;
        _fromCache = false;
      });
    } catch (e) {
      final cached = await _api.cachedExams();
      if (!mounted) return;
      setState(() {
        if (cached != null) {
          _exams = cached;
          _fromCache = true;
        } else {
          _error = '$e';
        }
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('考试安排'),
        actions: [
          IconButton(icon: const Icon(Remix.refresh_line), onPressed: _load),
        ],
      ),
      body: _buildBody(),
    );
  }

  Widget _buildBody() {
    if (_error != null) {
      return _ErrorView(message: _error!, onRetry: _load);
    }
    final exams = _exams;
    if (exams == null) {
      return const Center(child: CircularProgressIndicator());
    }
    if (exams.isEmpty) {
      return const Center(child: Text('暂无考试安排'));
    }
    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(12),
        children: [
          if (_fromCache) const _CacheBanner(),
          for (final (i, e) in exams.indexed)
            _ExamCard(exam: e, index: i + 1),
        ],
      ),
    );
  }
}

class _ExamCard extends StatelessWidget {
  final Exam exam;
  final int index; // 按考试顺序自编号：第 index 场
  const _ExamCard({required this.exam, required this.index});

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Card(
      margin: const EdgeInsets.symmetric(vertical: 4),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  child: Text(exam.courseName,
                      style: const TextStyle(
                          fontSize: 16, fontWeight: FontWeight.bold)),
                ),
                Container(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 8, vertical: 2),
                  decoration: BoxDecoration(
                    color: scheme.secondaryContainer,
                    borderRadius: BorderRadius.circular(4),
                  ),
                  child: Text('第$index场',
                      style: TextStyle(
                          fontSize: 11, color: scheme.onSecondaryContainer)),
                ),
              ],
            ),
            const SizedBox(height: 8),
            _row(Remix.time_line, exam.time),
            if (exam.location.isNotEmpty) _row(Remix.map_pin_line, exam.location),
            if (exam.seat.isNotEmpty) _row(Remix.mark_pen_line, '座位 ${exam.seat}'),
          ],
        ),
      ),
    );
  }

  Widget _row(IconData icon, String text) {
    return Padding(
      padding: const EdgeInsets.only(top: 4),
      child: Row(
        children: [
          Icon(icon, size: 15, color: Colors.grey[600]),
          const SizedBox(width: 6),
          Expanded(
              child: Text(text,
                  style: TextStyle(fontSize: 13, color: Colors.grey[800]))),
        ],
      ),
    );
  }
}

class _CacheBanner extends StatelessWidget {
  const _CacheBanner();

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.only(bottom: 8),
      padding: const EdgeInsets.symmetric(vertical: 8, horizontal: 12),
      decoration: BoxDecoration(
        color: Colors.orange[50],
        borderRadius: BorderRadius.circular(8),
      ),
      child: Row(
        children: [
          Icon(Remix.wifi_off_line, size: 16, color: Colors.orange[800]),
          const SizedBox(width: 8),
          Text('网络异常，显示的是本地缓存',
              style: TextStyle(fontSize: 12, color: Colors.orange[800])),
        ],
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
