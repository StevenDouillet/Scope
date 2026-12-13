class Clock {
  now = $state(new Date());

  /** Démarre le tic d'une seconde ; renvoie la fonction d'arrêt. */
  start(): () => void {
    const id = setInterval(() => (this.now = new Date()), 1000);
    return () => clearInterval(id);
  }
}

export const clock = new Clock();
