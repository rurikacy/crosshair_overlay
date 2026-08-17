import 'package:flutter/material.dart';

import 'screens/home_screen.dart';

void main() {
  runApp(const CrosshairApp());
}

class CrosshairApp extends StatelessWidget {
  const CrosshairApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: '准星助手',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        brightness: Brightness.dark,
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFF00FF9E),
          brightness: Brightness.dark,
        ),
        scaffoldBackgroundColor: const Color(0xFF0F1115),
      ),
      home: const HomeScreen(),
    );
  }
}
