import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import 'core/session.dart';
import 'features/home/home_page.dart';

void main() {
  runApp(const GsauToolApp());
}

class GsauToolApp extends StatelessWidget {
  const GsauToolApp({super.key});

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider(
      create: (_) => Session()..restore(),
      child: MaterialApp(
        title: '甘农教务',
        debugShowCheckedModeBanner: false,
        theme: ThemeData(
          colorSchemeSeed: const Color(0xFF2E7D32),
          useMaterial3: true,
        ),
        home: const HomePage(),
      ),
    );
  }
}
