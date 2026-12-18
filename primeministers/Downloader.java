package primeministers;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import condition.Condition;
import condition.Interval;
import condition.ValueHolder;

/**
 * ダウンローダ：CSVファイル・画像ファイル・サムネイル画像ファイルをダウンロードする。
 */
public class Downloader extends IO
{
	/**
	 * リダイレクトの最大追跡回数。
	 */
	private static final int MAX_REDIRECTS = 5;

	/**
	 * 接続および読み込みのタイムアウト（ミリ秒）。
	 */
	private static final int TIMEOUT_MS = 10000;

	/**
	 * ダウンローダのコンストラクタ。
	 * @param aTable テーブル
	 */
	public Downloader(Table aTable)
	{
		super(aTable);

		return;
	}

	/**
	 * ダウンロードしたCSVファイルの保存先パスを応答する。
	 * @return CSVファイルのローカルパス
	 */
	private String csvFilePath()
	{
		String csvUrl = this.attributes().csvUrl();
		int lastSlashIndex = csvUrl.lastIndexOf('/');
		ValueHolder<String> fileName = new ValueHolder<>(csvUrl);

		new Condition(() -> lastSlashIndex >= 0 && lastSlashIndex < csvUrl.length() - 1)
			.ifTrue(condition -> fileName.set(csvUrl.substring(lastSlashIndex + 1)));

		return this.attributes().baseDirectory() + fileName.get();
	}
	/**
	 * CSVファイルをダウンロードしてローカルに保存する。
	 */
	public void downloadCSV()
	{
		String csvUrl = this.attributes().csvUrl();
		String targetUrl = csvUrl.replaceFirst("^http://", "https://");
		List<String> csvLines = IO.readTextFromURL(targetUrl);

		new Condition(() -> csvLines != null && !csvLines.isEmpty())
			.ifThenElse(
				condition -> {
					File csvFile = new File(this.csvFilePath());
					this.ensureParentDirectory(csvFile);
					IO.writeText(csvLines, csvFile);
				},
				condition -> System.err.println("CSVのダウンロードに失敗しました: " + targetUrl)
			);

		return;
	}

	/**
	 * 指定URLのバイナリファイルを保存先ファイルへダウンロードする。
	 * @param urlString ダウンロード元URL
	 * @param outputFile 保存先ファイル
	 */
	private void downloadFile(String urlString, File outputFile)
	{
		ValueHolder<String> currentUrl = new ValueHolder<>(urlString);
		ValueHolder<Boolean> finished = new ValueHolder<>(false);
		ValueHolder<Integer> redirectCount = new ValueHolder<>(0);

		Condition shouldContinue = new Condition(() -> !finished.get() && redirectCount.get() < MAX_REDIRECTS);
		shouldContinue.whileTrue(condition -> {
			ValueHolder<HttpURLConnection> connectionHolder = new ValueHolder<>();
			try
			{
				URL url = URI.create(currentUrl.get()).toURL();
				HttpURLConnection connection = (HttpURLConnection) url.openConnection();
				connectionHolder.set(connection);
				connection.setInstanceFollowRedirects(false);
				connection.setConnectTimeout(TIMEOUT_MS);
				connection.setReadTimeout(TIMEOUT_MS);

				int responseCode = connection.getResponseCode();
				new Condition(() -> this.isRedirect(responseCode))
					.ifThenElse(
						redirectCondition -> {
							String location = connection.getHeaderField("Location");
							new Condition(() -> location != null && !location.isEmpty())
								.ifThenElse(
									locationCondition -> {
										String nextUrl = URI.create(currentUrl.get()).resolve(location).toString();
										currentUrl.set(nextUrl);
										redirectCount.setDo(count -> count + 1);
									},
									locationCondition -> {
										System.err.println("リダイレクト先が空です: " + currentUrl.get());
										finished.set(true);
									}
								);
						},
						redirectCondition -> new Condition(() -> responseCode == HttpURLConnection.HTTP_OK)
							.ifThenElse(
								okCondition -> {
									try (InputStream inputStream = connection.getInputStream())
									{
										this.ensureParentDirectory(outputFile);
										Files.copy(inputStream, outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
									}
									catch (IOException anException)
									{
										System.err.println("ファイルの保存に失敗しました (" + outputFile.getPath() + "): " + anException.getMessage());
									}
									finished.set(true);
								},
								okCondition -> {
									System.err.println("ダウンロード失敗 (HTTP " + responseCode + "): " + currentUrl.get());
									finished.set(true);
								}
							)
					);
			}
			catch (IOException | IllegalArgumentException anException)
			{
				System.err.println("ダウンロード中にエラーが発生しました (" + currentUrl.get() + "): " + anException.getMessage());
				finished.set(true);
			}
			finally
			{
				HttpURLConnection activeConnection = connectionHolder.get();
				new Condition(() -> activeConnection != null)
					.ifTrue(disconnectCondition -> activeConnection.disconnect());
			}
		});

		new Condition(() -> !finished.get())
			.ifTrue(condition -> System.err.println("リダイレクト上限を超えました: " + urlString));

		return;
	}

	/**
	 * 画像群をダウンロードする。
	 */
	public void downloadImages()
	{
		int indexOfImage = this.attributes().indexOfImage();
		this.downloadPictures(indexOfImage);

		return;
	}

	/**
	 * 画像群またはサムネイル画像群をダウンロードする。
	 * @param indexOfPicture 画像列またはサムネイル画像列のインデックス
	 */
	private void downloadPictures(int indexOfPicture)
	{
		new Condition(() -> indexOfPicture >= 0)
			.ifTrue(validIndexCondition -> {
				String baseUrl = this.attributes().baseUrl();
				String baseDirectory = this.attributes().baseDirectory();
				List<Tuple> tuples = this.tuples();

				Interval<Integer> rowInterval = new Interval<>(
					0,
					rowIndex -> rowIndex < tuples.size(),
					rowIndex -> rowIndex + 1
				);

				rowInterval.forEach(rowIndex -> {
					List<String> values = tuples.get(rowIndex).values();
					new Condition(() -> indexOfPicture < values.size())
						.ifTrue(columnCondition -> {
							String rawPath = values.get(indexOfPicture);
							new Condition(() -> rawPath != null && !rawPath.trim().isEmpty())
								.ifTrue(pathCondition -> {
									String trimmedPath = rawPath.trim();
									ValueHolder<String> relativePath = new ValueHolder<>(trimmedPath);
									new Condition(() -> trimmedPath.startsWith("/"))
										.ifTrue(slashCondition -> relativePath.set(trimmedPath.substring(1)));

									String imageUrl = baseUrl + relativePath.get();
									File outputFile = new File(baseDirectory + relativePath.get());

									new Condition(() -> !outputFile.isFile() || outputFile.length() == 0L)
										.ifTrue(missingCondition -> this.downloadFile(imageUrl, outputFile));
								});
						});
				});
			});

		return;
	}

	/**
	 * サムネイル画像群をダウンロードする。
	 */
	public void downloadThumbnails()
	{
		int indexOfThumbnail = this.attributes().indexOfThumbnail();
		this.downloadPictures(indexOfThumbnail);

		return;
	}

	/**
	 * 保存先ファイルの親ディレクトリが存在しなければ作成する。
	 * @param targetFile 保存先ファイル
	 */
	private void ensureParentDirectory(File targetFile)
	{
		File parentDirectory = targetFile.getParentFile();
		new Condition(() -> parentDirectory != null && !parentDirectory.exists())
			.ifTrue(condition -> parentDirectory.mkdirs());

		return;
	}

	/**
	 * HTTPステータスコードがリダイレクトかどうかを応答する。
	 * @param statusCode HTTPステータスコード
	 * @return リダイレクトなら true
	 */
	private boolean isRedirect(int statusCode)
	{
		return statusCode == HttpURLConnection.HTTP_MOVED_PERM
			|| statusCode == HttpURLConnection.HTTP_MOVED_TEMP
			|| statusCode == HttpURLConnection.HTTP_SEE_OTHER
			|| statusCode == 307
			|| statusCode == 308;
	}

	/**
	 * CSVファイルをダウンロードしてテーブルに読み込み、画像群とサムネイル画像群をダウンロードする。
	 */
	public void perform()
	{
		this.downloadCSV();

		File csvFile = new File(this.csvFilePath());
		new Condition(() -> csvFile.isFile() && csvFile.length() > 0L)
			.ifTrue(condition -> {
				Reader aReader = new Reader(this.table(), csvFile.getPath());
				aReader.perform();
				this.downloadImages();
				this.downloadThumbnails();
			});

		return;
	}
}