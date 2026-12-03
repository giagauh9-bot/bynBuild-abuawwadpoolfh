import 'package:flutter/material.dart';
import 'ui/home.dart';

void main() => runApp(const PoolApp());

class PoolApp extends StatelessWidget {
  const PoolApp({super.key});
  @override
  Widget build(BuildContext c) => MaterialApp(
        debugShowCheckedModeBanner: false,
        theme: ThemeData(
          colorScheme: ColorScheme.fromSeed(
              seedColor: const Color(0xFF00E676), brightness: Brightness.dark),
          useMaterial3: true,
        ),
        locale: const Locale('ar'),
        home: const HomePage(),
      );
}