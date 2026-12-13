package com.roscoes.voiceuniverse;

interface ICallAudioService {
    String probeCallRoute();
    String startLiveEffect(int effectMode);
    void stopLiveEffect();
}
