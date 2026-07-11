import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:remixicon/remixicon.dart';

import '../../core/http_client.dart';
import '../../core/session.dart';
import '../../jwxt/api.dart';
import '../../jwxt/models.dart';
import '../../jwxt/stats.dart';

/// 成绩页：顶部总体统计卡，下面按学期分组列出成绩。
///
/// 进入即抓一次；抓取失败回退本地缓存并提示。
class GradesPage extends StatefulWidget {
  const GradesPage({super.key});

  @override
  State<GradesPage> createState() => _GradesPageState();
}

class _GradesPageState extends State<GradesPage> {
  late final JwxtApi _api;
  List<Grade>? _grades;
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
      _grades = null;
    });
    try {
      final list = await _api.grades();
      if (!mounted) return;
      setState(() {
        _grades = list;
        _fromCache = false;
      });
    } catch (e) {
      final cached = await _api.cachedGrades();
      if (!mounted) return;
      setState(() {
        if (cached != null) {
          _grades = cached;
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
        title: const Text('成绩查询'),
        actions: [
          IconButton(
            icon: const Icon(Remix.refresh_line),
            onPressed: _load,
          ),
        ],
      ),
      body: _buildBody(),
    );
  }

  Widget _buildBody() {
    if (_error != null) {
      return _ErrorView(message: _error!, onRetry: _load);
    }
    final grades = _grades;
    if (grades == null) {
      return const Center(child: CircularProgressIndicator());
    }
    if (grades.isEmpty) {
      return const Center(child: Text('暂无成绩记录'));
    }
    final terms = groupByTerm(grades);
    final overall = GradeStats.of(grades);
    return RefreshIndicator(
      onRefresh: _load,
      child: ListView(
        padding: const EdgeInsets.all(12),
        children: [
          if (_fromCache) const _CacheBanner(),
          _OverallCard(stats: overall),
          const SizedBox(height: 8),
          for (final t in terms) _TermSection(term: t),
        ],
      ),
    );
  }
}

/// 顶部总体统计卡：加权平均绩点、加权平均分、总学分、门数。
class _OverallCard extends StatelessWidget {
  final GradeStats stats;
  const _OverallCard({required this.stats});

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Card(
      color: scheme.primaryContainer,
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 16, horizontal: 12),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.spaceAround,
          children: [
            _StatCell('平均绩点', stats.avgGradePoint.toStringAsFixed(2)),
            _StatCell('平均分', stats.avgScore.toStringAsFixed(1)),
            _StatCell('总学分', _trim(stats.totalCredit)),
            _StatCell('门数', '${stats.courseCount}'),
          ],
        ),
      ),
    );
  }
}

class _StatCell extends StatelessWidget {
  final String label;
  final String value;
  const _StatCell(this.label, this.value);

  @override
  Widget build(BuildContext context) {
    final scheme = Theme.of(context).colorScheme;
    return Column(
      children: [
        Text(value,
            style: TextStyle(
                fontSize: 22,
                fontWeight: FontWeight.bold,
                color: scheme.onPrimaryContainer)),
        const SizedBox(height: 4),
        Text(label,
            style: TextStyle(fontSize: 12, color: scheme.onPrimaryContainer)),
      ],
    );
  }
}

/// 一个学期一段：学期标题 + 该学期小计 + 课程卡片。
class _TermSection extends StatelessWidget {
  final TermGrades term;
  const _TermSection({required this.term});

  @override
  Widget build(BuildContext context) {
    final s = term.stats;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(4, 12, 4, 6),
          child: Row(
            children: [
              Text(term.term,
                  style: const TextStyle(
                      fontSize: 15, fontWeight: FontWeight.bold)),
              const Spacer(),
              Text('绩点 ${s.avgGradePoint.toStringAsFixed(2)}  '
                  '均分 ${s.avgScore.toStringAsFixed(1)}  '
                  '${_trim(s.totalCredit)} 学分',
                  style: TextStyle(fontSize: 12, color: Colors.grey[600])),
            ],
          ),
        ),
        for (final g in term.grades) _GradeTile(grade: g),
      ],
    );
  }
}

class _GradeTile extends StatelessWidget {
  final Grade grade;
  const _GradeTile({required this.grade});

  @override
  Widget build(BuildContext context) {
    final numeric = grade.numericScore;
    final pass = numeric == null || numeric >= 60;
    final scoreColor = pass ? Colors.green[700] : Colors.red[600];
    return Card(
      margin: const EdgeInsets.symmetric(vertical: 3),
      child: ListTile(
        dense: true,
        title: Text(grade.courseName,
            maxLines: 1, overflow: TextOverflow.ellipsis),
        subtitle: Text(
            '${grade.courseType} · ${_trim(grade.credit)}学分'
            '${grade.gradePoint != null ? " · 绩点${grade.gradePoint}" : ""}',
            style: const TextStyle(fontSize: 12)),
        trailing: Text(grade.score,
            style: TextStyle(
                fontSize: 18, fontWeight: FontWeight.bold, color: scoreColor)),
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

/// 学分去掉多余小数：3.0 -> "3"，1.5 -> "1.5"。
String _trim(double v) =>
    v == v.roundToDouble() ? v.toInt().toString() : v.toString();
