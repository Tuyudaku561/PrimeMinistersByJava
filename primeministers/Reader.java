package primeministers;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.ArrayList;
import utility.StringUtility;
import condition.Interval;

/**
 * リーダ：情報を記したCSVファイルを読み込んでテーブルに仕立て上げる。
 */
public class Reader extends IO
{
	String filename;
	/**
	 * リーダのコンストラクタ。
	 * @param aTable テーブル
	 */
	public Reader(Table aTable, String filename)
	{
		super(aTable);
		this.filename = filename;
		return;
	}

	/**
	 * ダウンロードしたCSVファイルを読み込む。
	 */
	public void perform()
	{
		List<String> csv_list = IO.readTextFromFile(this.filename);

		// 1行目（インデックス0）を属性名（ヘッダ）としてテーブルのAttributesに設定
		Attributes attributes = this.table().attributes();
		attributes.names().clear();
		attributes.names().addAll(Arrays.asList(csv_list.get(0).split(",")));

		// 2行目以降（インデックス1以降）を1行ずつTupleにしてテーブルに追加
		Consumer<Integer> loopPassage = row_index -> { 
			List<String> values = Arrays.asList(csv_list.get(row_index).split(","));
			Tuple a_tuple = new Tuple(attributes, values);
			this.table().add(a_tuple); };
		Interval<Integer> anInterval = new Interval<>(1, row_index -> row_index < csv_list.size(), row_index -> row_index+1);
		anInterval.forEach(loopPassage);


		return;
	}
}
