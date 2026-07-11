import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:remixicon/remixicon.dart';

import '../../auth/login_webview.dart';
import '../../core/session.dart';
import '../exams/exams_page.dart';
import '../grades/grades_page.dart';
import '../schedule/schedule_page.dart';

class HomePage extends StatelessWidget {
  const HomePage({super.key});

  void _openLogin(BuildContext context) {
    final session = context.read<Session>();
    Navigator.of(context).push(MaterialPageRoute(
      builder: (_) => LoginWebView(
        session: session,
        onLoggedIn: () {
          Navigator.of(context).pop();
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('登录成功')),
          );
        },
      ),
    ));
  }

  @override
  Widget build(BuildContext context) {
    final session = context.watch<Session>();

    return Scaffold(
      appBar: AppBar(
        title: const Text('甘农教务'),
        actions: [
          if (session.isLoggedIn)
            IconButton(
              icon: const Icon(Remix.logout_box_r_line),
              tooltip: '退出登录',
              onPressed: () => session.clear(),
            ),
        ],
      ),
      body: session.isLoggedIn
          ? _buildDashboard(context)
          : _buildLoginPrompt(context),
    );
  }

  Widget _buildLoginPrompt(BuildContext context) {
    return Center(
      child: Column(
        mainAxisSize: MainAxisSize.min,
        children: [
          const Icon(Remix.graduation_cap_line, size: 72, color: Colors.green),
          const SizedBox(height: 16),
          const Text('还没有登录教务系统'),
          const SizedBox(height: 24),
          FilledButton.icon(
            onPressed: () => _openLogin(context),
            icon: const Icon(Remix.login_box_line),
            label: const Text('扫码/短信登录'),
          ),
        ],
      ),
    );
  }

  Widget _buildDashboard(BuildContext context) {
    final items = [
      (_Feature.grades, Remix.file_list_3_line, '成绩查询'),
      (_Feature.schedule, Remix.calendar_2_line, '我的课表'),
      (_Feature.exams, Remix.quill_pen_line, '考试安排'),
    ];
    return GridView.count(
      crossAxisCount: 2,
      padding: const EdgeInsets.all(16),
      mainAxisSpacing: 16,
      crossAxisSpacing: 16,
      children: [
        for (final (feature, icon, label) in items)
          Card(
            child: InkWell(
              onTap: () => _onFeatureTap(context, feature),
              child: Column(
                mainAxisAlignment: MainAxisAlignment.center,
                children: [
                  Icon(icon, size: 40, color: Colors.green),
                  const SizedBox(height: 12),
                  Text(label, style: const TextStyle(fontSize: 16)),
                ],
              ),
            ),
          ),
      ],
    );
  }

  void _onFeatureTap(BuildContext context, _Feature feature) {
    final page = switch (feature) {
      _Feature.grades => const GradesPage(),
      _Feature.schedule => const SchedulePage(),
      _Feature.exams => const ExamsPage(),
    };
    Navigator.of(context).push(MaterialPageRoute(builder: (_) => page));
  }
}

enum _Feature { grades, schedule, exams }
