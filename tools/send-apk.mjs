#!/usr/bin/env node
/**
 * Sends the game APK to Telegram. Reuses the library of FINANCE-GOAL-1300K/services/telegram-apk
 * (same bot, same .env), with this game's own caption. Always shows the chat and asks before posting.
 *   node tools/send-apk.mjs <apk> [--chat NAME] [--note "text"] [--dry-run] [--yes]
 */
import path from 'node:path';
import readline from 'node:readline/promises';
import { fileURLToPath } from 'node:url';

const HERE = path.dirname(fileURLToPath(import.meta.url));
const SERVICE = path.resolve(HERE, '../../../FINANCE-GOAL-1300K/services/telegram-apk');
const { captionFor, megabytes, readApk } = await import(path.join(SERVICE, 'lib/apk.mjs'));
const { chatsOf, loadSettings } = await import(path.join(SERVICE, 'lib/env.mjs'));
const { DEFAULT_API, createTelegram } = await import(path.join(SERVICE, 'lib/telegram.mjs'));
const { parseArgs, pickChat } = await import(path.join(SERVICE, 'send-apk.mjs'));

async function main(argv) {
  const opts = parseArgs(argv);
  const settings = loadSettings(path.join(SERVICE, '.env'), process.env);
  const tg = createTelegram({ token: settings.TELEGRAM_TOKEN, baseUrl: settings.TELEGRAM_API_BASE || DEFAULT_API });
  const chat = pickChat(chatsOf(settings), opts.chat);
  const me = await tg.getMe();
  const info = await tg.getChat(chat.id);
  console.log(`bot:  @${me.username}`);
  console.log(`chat: ${info.title ?? info.username ?? info.first_name} (${info.type}, ${chat.name})`);
  const apk = readApk(opts.file);
  const caption = captionFor(apk, { name: 'Papai Vai Me Levar à Escola', extra: opts.note })
    .replace('Android test build (debug, not for the Play Store)', 'jogo Android (instalar pelo Telegram)');
  console.log(`file: ${apk.filename} (${megabytes(apk.size)})`);
  console.log(`caption:\n${caption.split('\n').map((l) => `  ${l}`).join('\n')}`);
  if (opts.dryRun) { console.log('dry run: nothing was sent'); return 0; }
  if (!opts.yes) {
    if (!process.stdin.isTTY) throw new Error('cannot ask for confirmation here: run it in a terminal, or pass --yes');
    const rl = readline.createInterface({ input: process.stdin, output: process.stdout });
    const answer = await rl.question(`Send it to "${info.title ?? chat.name}" (${info.type}), where other people may see it? [y/N] `);
    rl.close();
    if (!/^y(es)?$/i.test(answer.trim())) { console.log('not sent'); return 1; }
  }
  const sent = await tg.sendDocument({ chatId: chat.id, bytes: apk.bytes, filename: apk.filename, caption });
  console.log(`sent: message ${sent.message_id} in ${chat.name}`);
  return 0;
}

main(process.argv.slice(2)).then((code) => process.exit(code), (e) => { console.error(`ERROR: ${e.message}`); process.exit(2); });
