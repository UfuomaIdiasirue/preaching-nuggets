// Run: node test.mjs  — tests pure logic inside index.html, no browser needed.
import { readFileSync } from 'node:fs';
import assert from 'node:assert';
const html = readFileSync(new URL('./index.html', import.meta.url), 'utf8');
const pure = html.split('//PURE START')[1].split('//PURE END')[0];
const api = new Function(pure + ';return {fmt,splitSentences,versesIn,scoreSentence,rankNuggets,isLiveNugget,captionFor,songRank,extFor,LIVE_THRESHOLD}')();

assert.equal(api.fmt(65), '01:05');
const sample = 'Grace is not an excuse to stay down. God lifts the humble in due season. James 4 verse 10 says humble yourselves before the Lord and He will lift you up. The hall was full and people sat down quietly today.';
const nuggets = api.rankNuggets(sample, 8);
assert.ok(nuggets.length >= 3, 'nuggets ranked');
assert.ok(nuggets[0].score >= nuggets.at(-1).score, 'sorted by score');
assert.ok(api.isLiveNugget('Faith is trusting God when you cannot trace God.'), 'live nugget releases');
assert.ok(!api.isLiveNugget('The hall was full and people sat down quietly today.'), 'plain line does not release live');
assert.deepEqual(api.versesIn('Romans 8 verse 28 and James 4:10'), ['Romans 8 verse 28', 'James 4:10']);
assert.ok(api.captionFor('Grace lifts you.', 'Pastor Grace', 'Grace House', 'Facebook').includes('#PreachingNuggets'));
assert.ok(api.captionFor('x'.repeat(400), '', 'Grace House', 'X').length <= 280, 'X caption capped');
assert.ok(!api.captionFor('Grace lifts you.', '', '', 'WhatsApp').includes('#'), 'WhatsApp plain');
const songs = api.songRank([
  { trackName: 'Amazing Grace', artistName: 'A', albumName: 'One', plainLyrics: 'SECRET LYRICS' },
  { trackName: 'Amazing Grace', artistName: 'A', albumName: 'One' },
  { trackName: 'Other Song', artistName: 'B' },
], 'Amazing grace how sweet the sound');
assert.equal(songs[0].title, 'Amazing Grace');
assert.equal(songs.length, 2, 'deduped');
assert.ok(!JSON.stringify(songs).includes('SECRET'), 'lyrics never carried into results');
assert.equal(api.extFor('audio/mpeg', ''), '.mp3');
assert.equal(api.extFor('video/mp4', 'clip.mov'), '.mov');
// Flow guards present in page
for (const needle of ['Start listening','Audio input','modeChoir','releaseLiveNuggets','approved','Find inputs','wakeLock','lrclib.net'])
  assert.ok(html.includes(needle), 'page has ' + needle);
console.log('All Preaching Nuggets tests passed.');
