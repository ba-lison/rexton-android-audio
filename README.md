# Rexton M-Core R312 40: música do Android nos aparelhos auditivos

Sou o Alison, do Brasil. Queria dar um presente de Natal pra minha esposa. Ela já conseguia ouvir música do iPhone direto nos dois aparelhos auditivos. Queria que ela pudesse fazer o mesmo no Galaxy.

Aqui no Brasil é difícil conseguir o Smart Mic. Quando procurei, encontrei o acessório por mais de R$ 1.700. É muito dinheiro pra gente, então resolvi tentar fazer a transmissão funcionar sem ele.

Eu não sou desenvolvedor. Com o avanço da inteligência artificial, achei que talvez conseguisse ir mais longe. Usei IA pra pesquisar, escrever código e testar o que dava pra fazer no celular que eu tinha em mãos.

A [Apple lista o M-Core R312 como compatível com o iPhone](https://support.apple.com/pt-br/106341). Para Android, encontrei [documentação da Rexton sobre transmissão direta em modelos mais novos, como o BiCore](https://www.rexton.com/pt-br/support/compatibility/). Não encontrei instruções nem uma implementação que fizesse isso no nosso M-Core R312 40.

Testei com um Galaxy S26 Ultra. Consegui conectar e ler os dois aparelhos por Bluetooth. Eles responderam aos controles MFi, mas nenhum apresentou o serviço de áudio ASHA que o Android procura. O Galaxy não ofereceu os aparelhos como saída de música. Foi aí que eu parei.

Estou deixando aqui [o código e os testes](EXPERIMENTS.md), [os resultados](results.json) e [tudo que consegui descobrir](research/Diagnostico.md). Ainda não sei se dá pra resolver só com software.

Se você já conseguiu ouvir música nos dois lados com esse modelo e um Android, por favor, [me conta como fez](https://github.com/ba-lison/rexton-android-audio/issues). Se está tentando também, me diz como posso ajudar. Posso testar no par que tenho aqui. Quem sabe alguém consegue ir mais longe do que eu.

## English

I'm Alison, from Brazil. For Christmas, I wanted my wife to be able to listen to music on her Galaxy through both of her Rexton M-Core R312 40 hearing aids, just as she could with an iPhone. The Smart Mic is hard to find here. The one I found cost over R$1,700, which is a lot of money for us.

I'm not a developer. With the progress AI has made, I thought I might have a shot at getting this working. I used AI to help me research, write code and test it on a Galaxy S26 Ultra.

Apple lists this model as Made for iPhone. I found documentation for direct Android streaming on newer Rexton models, but nothing that showed me how to do it on this pair. Both aids responded to MFi status reads over Bluetooth LE. Neither exposed ASHA, and Android never offered them as a media output.

I'm sharing [my findings](ENGLISH.md) and [the tests](EXPERIMENTS.md) in case someone can take this further. If you get it working, please [tell me how](https://github.com/ba-lison/rexton-android-audio/issues). If you're still working on it, tell me what I can do to help.

Alison Cruz · [MIT](LICENSE)
