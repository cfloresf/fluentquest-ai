export function speakEnglish(text: string, slow = false): void {
  if (!('speechSynthesis' in window)) return;
  window.speechSynthesis.cancel();
  const utter = new SpeechSynthesisUtterance(text);
  utter.lang = 'en-US';
  utter.rate = slow ? 0.78 : 0.98;
  const voices = window.speechSynthesis.getVoices();
  const enVoice = voices.find((v) => v.lang.startsWith('en-US')) || voices.find((v) => v.lang.startsWith('en'));
  if (enVoice) utter.voice = enVoice;
  window.speechSynthesis.speak(utter);
}

export interface SpeechSession {
  stop: () => void;
}

export function startSpeechRecognition(
  onTranscript: (text: string, isFinal: boolean) => void,
  onError: (msg: string) => void
): SpeechSession | null {
  const w = window as unknown as {
    SpeechRecognition?: new () => SpeechRecognitionLike;
    webkitSpeechRecognition?: new () => SpeechRecognitionLike;
  };
  const Ctor = w.SpeechRecognition || w.webkitSpeechRecognition;
  if (!Ctor) {
    onError('Tu navegador no soporta reconocimiento de voz. Usa Google Chrome en Android.');
    return null;
  }

  const rec = new Ctor();
  rec.lang = 'en-US';
  rec.interimResults = true;
  rec.continuous = false;

  rec.onresult = (event: SpeechRecognitionEventLike) => {
    let text = '';
    let final = false;
    for (let i = 0; i < event.results.length; i++) {
      text += event.results[i][0].transcript;
      if (event.results[i].isFinal) final = true;
    }
    onTranscript(text.trim(), final);
  };

  rec.onerror = (e: { error: string }) => {
    if (e.error !== 'no-speech' && e.error !== 'aborted') {
      onError(`Error de micrófono: ${e.error}`);
    }
  };

  rec.start();
  return { stop: () => rec.stop() };
}

interface SpeechRecognitionLike {
  lang: string;
  interimResults: boolean;
  continuous: boolean;
  onresult: (e: SpeechRecognitionEventLike) => void;
  onerror: (e: { error: string }) => void;
  start: () => void;
  stop: () => void;
}

interface SpeechRecognitionEventLike {
  results: {
    length: number;
    [index: number]: {
      isFinal: boolean;
      [index: number]: { transcript: string };
    };
  };
}
