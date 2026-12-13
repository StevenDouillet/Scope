/** Libellés réels de l'utilisateur, cas de test des étiquettes automatiques. */
const RAW = `- Site TireBreakerz
- Site SweetDanses
- Dashboard perso chrome
  --> Revoir le design
  --> Revoir la techno et versionner
  --> Système de checklist
  --> Synchro avec sso google
  --> Visu application apple
- Site et mod Ghost asseto corsa
- Site système de gestion d'agents skills etc IA
- Site StevenDouillet avec x projets etc
- Projet Boitier led clignotantes tunning
- Application visualisation OBD
- Plugin MC backpack
- Plugin MC waystone
- Plugin MC tombe
- Plugin MC 
- Jeux switch ?
- Simulation réglages jantes site
- 



TODO : 
- Check remboursement Higgfields
- Check kdo pas recu
- Montage pneu audi tt 
- Prendre un VPS
- Check les cadeaux de noel
- Faire les docs emmenagement nouvelle locataire
- Préparer la déclaration LMNP
- Chercher un job
OK - Annuler RDV job vendredi
- Répondre sur LinkedIn
- Kdo tee shirts
- Extension amortisseurs
- Kit frein TT ? et carter d'huile
- Tester vidéo montage couture
- Contacter K par K
- TT Clignotant
- TT sondes + frein
- TT filtre carburant
- Planches cuisine
- Poncer et finir meuble brigitte
- Remove ancienne mutuelle
- Vidéo récap drift 2027
- Jeux UNO melenchon
- Kdo parents de chat
`;

export const SAMPLE_TEXTS: string[] = RAW.split(/\n/)
  .map((l) => l.replace(/^\s*(?:OK\s*-|-->|-)\s*/, '').trim())
  .filter((l) => l && l !== 'TODO :');
