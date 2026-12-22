package primeministers;

import condition.Condition;
import condition.Interval;

import java.util.List;

/**
 * タプル：情報テーブルの中の各々のレコード。
 */
public class Tuple extends Object
{
	/**
	 * 属性リストを記憶するフィールド。
	 */
	private Attributes attributes;

	/**
	 * 値リストを記憶するフィールド。
	 */
	private List<String> values;

	/**
	 * 属性リストと値リストからタプルを作るコンストラクタ。
	 * @param instanceOfAttributes 属性リスト
	 * @param valueCollection 値リスト
	 */
	public Tuple(Attributes instanceOfAttributes, List<String> valueCollection)
	{
		super();

		this.attributes = instanceOfAttributes;
		this.values = valueCollection;

		return;
	}

	/**
	 * 属性リストを応答する。
	 * @return 属性リスト
	 */
	public Attributes attributes()
	{
		return this.attributes;
	}

	/**
	 * 自分自身を文字列にして、それを応答する。
	 * @return 自分自身の文字列
	 */
	public String toString()
	{
		StringBuffer aBuffer = new StringBuffer();
		Class<?> aClass = this.getClass();
		aBuffer.append(aClass.getName());
		aBuffer.append("[");
		List<String> values = this.values();
		new Interval<Integer>(
			0,
			index -> index < values.size(),
			index -> index + 1
		).forEach(index -> {
			new Condition(() -> index != 0).ifTrue(condition -> aBuffer.append(","));
			aBuffer.append(this.attributes().at(index));
			aBuffer.append("(" + values.get(index) + ")");
		});
		aBuffer.append("]");

		return aBuffer.toString();
	}

	/**
	 * 値リストを応答する。
	 * @return 値リスト
	 */
	public List<String> values()
	{
		return this.values;
	}
}
