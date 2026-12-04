# condition ライブラリの使い方

このライブラリは、`Supplier<Boolean>` による条件分岐・繰り返し、値を更新しながらの反復処理を提供します。Java のラムダ式と `java.util.function` の関数型インターフェースを使います。

> このディレクトリの Java ファイルは `.class` ファイルから逆コンパイルされたものです。下記は提示された実装に基づく説明です。特に後述する不整合があるため、制御フロー用メソッドは記載の制約を確認して利用してください。

## コンパイル

JDK がインストールされている場合、このディレクトリでコンパイルできます。

```sh
javac -d out *.java
```

クラスは `condition` パッケージに属します。`Example` は Swing の確認ダイアログを表示するサンプルです。

```sh
java -cp out condition.Example
```

## 条件分岐: `Condition`

`Condition` は真偽値を返す `Supplier<Boolean>` を受け取り、分岐や条件付きループに使います。Supplier は評価時点で実行されるため、`ValueHolder` などの現在値を参照する条件に向いています。

```java
import condition.Condition;

int number = 3;
Condition isPositive = new Condition(() -> number > 0);

isPositive.ifThenElse(
    condition -> System.out.println("正の数です"),
    condition -> System.out.println("0 以下です")
);
```

分岐メソッドには `Runnable` 版と `Consumer<Condition>` 版があります。提示された実装では、**正しく分岐する必要がある場合は `Consumer<Condition>` 版を使ってください**。`Runnable` 版の `ifThenElse` は真偽にかかわらず第 2 の処理を呼び出す実装になっています。`ifTrue` / `ifFalse` の `Runnable` 版もこの影響を受けます。

`Consumer<Condition>` 版は `ifTrue`、`ifFalse`、`ifThenElse` を利用できます。たとえば次のように書けます。

```java
new Condition(() -> number % 2 == 0)
    .ifTrue(condition -> System.out.println("偶数です"));
```

### `if` 系メソッドに渡す処理の注意

`ifTrue` / `ifFalse` / `ifThenElse` に渡す処理は `Runnable` または `Consumer<Condition>` です。どちらも値を返さないため、コールバック内で値を `return` して呼び出し元のメソッドへ返すことはできません。また、コールバック内の `return;` はコールバックだけを終了し、外側のメソッドからは戻りません。

```java
int score = 75;
Condition isPassing = new Condition(() -> score >= 60);

// コンパイルエラー: ifTrue の処理は値を返せない
isPassing.ifTrue(condition -> {
    return "合格";
});
```

また、ラムダ式から参照するローカル変数は `final` または実質的に `final` である必要があります。そのため、次のように通常のローカル変数を書き換えるとコンパイルエラーになります。

```java
int score = 75;
Condition isPassing = new Condition(() -> score >= 60);
String result = "不合格";
isPassing.ifTrue(condition -> result = "合格"); // コンパイルエラー
```

条件に応じて値を作り、後で呼び出し元に返すには `ValueHolder` に格納します。

```java
import condition.Condition;
import condition.ValueHolder;

String getResult(int score) {
    ValueHolder<String> result = new ValueHolder<>("不合格");
    Condition isPassing = new Condition(() -> score >= 60);

    isPassing.ifTrue(condition -> result.set("合格"));

    return result.get();
}
```

この例では、`score` が 60 以上なら結果を「合格」に更新し、それ以外なら初期値の「不合格」を返します。`ValueHolder` 自体の変数は再代入せず、中身を `set` で更新するため、ラムダ式から利用できます。なお、`Runnable` 版の分岐には前述の実装不整合があるため、上例のように `condition -> ...` と書く `Consumer<Condition>` 版を使用してください。処理が検査例外を送出する場合は、その例外をラムダ内で処理する必要があります。

## 条件付きループ: `Condition`

`whileTrue` は条件が真の間、`whileFalse` は条件が偽の間、処理を繰り返します。ループの各回で条件が再評価されるので、処理内で条件に関係する値を更新してください。

```java
import condition.Condition;
import condition.ValueHolder;

ValueHolder<Integer> counter = new ValueHolder<>(0);
Condition belowLimit = new Condition(() -> counter.get() < 5);

belowLimit.whileTrue(condition -> {
    System.out.println(counter.get());
    counter.setDo(value -> value + 1);
});
```

## 値の保持と更新: `ValueHolder<Value>`

`ValueHolder` は値を保持し、取得・置換・関数による更新を行います。更新系メソッドは**更新前の値**を返します。

| メソッド | 動作 | 戻り値 |
| --- | --- | --- |
| `get()` | 現在値を取得 | 現在値 |
| `set(value)` | 値を置換 | 置換前の値 |
| `setDo(function)` | 現在値に関数を適用して置換 | 更新前の値 |
| `getAndSetDo(function)` | 現在値を取得して関数で更新 | 更新前の値 |

```java
import condition.ValueHolder;

ValueHolder<Integer> count = new ValueHolder<>(10);
int oldValue = count.getAndSetDo(value -> value + 1); // oldValue は 10、現在値は 11
```

引数なしのコンストラクターでは初期値は `null` です。数値などの演算に使う場合は、初期値を指定してください。

## 範囲反復: `Interval<Value>`

`Interval` は開始値、継続条件、次の値を計算する関数を受け取ります。継続条件が真である間、現在値を `forEach` に渡し、その後 step 関数で次の値に進みます。終端を含めるかどうかは継続条件で決まります。

```java
import condition.Interval;

Interval<Integer> numbers = new Interval<>(
    0,                   // 開始値
    value -> value <= 5, // 継続条件: 5 を含む
    value -> value + 1   // 次の値
);

numbers.forEach(value -> System.out.println(value));
```

`forEach(BiConsumer<Value, Interval<Value>>)` を使うと、コールバック内で現在の `Interval` インスタンスも受け取れます。

```java
numbers.forEach((value, interval) -> {
    System.out.println(value);
});
```

## ループの中断と例外

`Condition` と `Interval` には、それぞれ `_break_()` と `_return_()` があり、呼び出すと `ConditionException` または `IntervalException` を送出します。名前上の意図は、`_break_()` が反復の中断、`_return_()` が呼び出し元への制御移動です。

ただし、提示された実装ではループ内での例外処理と `isBreakThenElse` / `isReturnThenElse` の分岐処理に不整合があります。`_break_()` を含む例外はループ内で抑制されず外へ伝播することがあり、例外判定ヘルパーの各分岐も意図どおりには動作しません。ループ制御に頼るコードでは、例外を呼び出し元で捕捉して `isBreak()` / `isReturn()` を確認し、該当しない例外は再送出してください。

```java
try {
    new Condition(() -> true).whileTrue(condition -> {
        if (shouldStop()) {
            condition._break_();
        }
        doWork();
    });
} catch (ConditionException exception) {
    if (!exception.isBreak()) {
        throw exception;
    }
    // break と判定できた場合の後処理
}
```

`Interval` の場合も同様に `IntervalException` を捕捉し、`isBreak()` / `isReturn()` で判定します。これらの判定メソッドは、例外が対応するインスタンスの `_break_()` または `_return_()` によって生成されたものかを確認します。意図したループ制御を確実に行うには、利用前に実装の修正・検証を行うか、通常の Java の `break` / `return` を使ってください。

## 主なクラス

| クラス | 用途 |
| --- | --- |
| `Condition` | 条件分岐、条件付きループ |
| `Interval<Value>` | 値の遷移関数による反復 |
| `ValueHolder<Value>` | 変更可能な値の保持 |
| `ConditionException` | `Condition` の `_break_()` / `_return_()` が送出 |
| `IntervalException` | `Interval` の `_break_()` / `_return_()` が送出 |
| `Example` | 各クラスの利用例。実行時に Swing ダイアログを表示 |
