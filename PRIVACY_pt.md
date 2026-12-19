# Política de privacidade do Alarmanac

Última atualização: 19/12/2026. O texto de referência é o inglês em
[PRIVACY.md](PRIVACY.md); esta é a tradução para o português do Brasil.

## Em resumo

O Alarmanac não coleta, não salva em servidores, não compartilha e não vende dados
pessoais. O app não tem permissão de acesso à internet, então não consegue enviar
dados para lugar nenhum. Não há anúncios, estatísticas de uso nem contas.

## Dados que o app usa no seu celular

| Dado | Para quê | É salvo? | É compartilhado? |
|---|---|---|---|
| Seus alarmes (horário, dias de repetição, marcador, leitura dos compromissos sim/não, toque escolhido, volume crescente, vibração, cor) | Para tocar na hora certa, do jeito que você configurou | Sim, só no armazenamento privado do app no seu celular | Não |
| As opções do app (formato da hora, tema, agendas que não são lidas) | Para mostrar o app e ler as agendas como você escolheu; as agendas são salvas como números internos, não pelo nome | Sim, só no seu celular | Não |
| A lista de agendas do seu celular (nome, conta, cor) | Para você escolher quais agendas são lidas | Não: lida enquanto a tela de opções está aberta | Não |
| Os compromissos de hoje (título, hora de início e de fim) | Para lê-los em voz alta depois que você desliga um alarme com a leitura ativada | Não: lidos quando necessário e mantidos só na memória enquanto são falados | Não |

O acesso à agenda (`READ_CALENDAR`) só é pedido na primeira vez que você ativa a
leitura dos compromissos ou toca em "Permitir acesso" na escolha das agendas. Você
pode recusar ou revogar a qualquer momento: os alarmes continuam funcionando sem ele.

A leitura usa o mecanismo de conversão de texto em voz instalado no seu celular. O
texto dos compromissos é passado para esse mecanismo no próprio aparelho; como ele
trata o texto depende do fornecedor.

## Backups

Seus alarmes e opções podem ser incluídos no backup do Android do seu celular, se
você o ativou nas configurações do sistema. Os compromissos da agenda nunca fazem
parte dele.

## Relatórios de bugs

"Informar um bug" no app só abre uma página do GitHub no seu navegador. O formulário
é preenchido com a versão do app, a versão do Android, o modelo do celular e o idioma
do app, e nada é enviado até você mesmo enviar no GitHub, de acordo com a política de
privacidade do GitHub.

Se o app fechar por causa de um erro, ele salva no seu celular um breve relatório do
erro (versão do app e do Android, modelo do celular, idioma do app e detalhes
técnicos do erro; nenhum dado da agenda e nenhum marcador de alarme). Ele não faz
parte dos backups. Na próxima abertura, o app pergunta se você quer enviá-lo: por
e-mail, com o seu próprio app de e-mail, ou no GitHub, no navegador. Você pode ler e
alterar o relatório antes de enviar. "Não, obrigado" apaga o relatório, e um
relatório com mais de 30 dias é apagado sem perguntar. Nada é enviado
automaticamente.

## Crianças

O app não é voltado para crianças e não coleta dados de ninguém.

## Alterações

As alterações desta política aparecem no histórico do repositório e nas novidades do
app.

## Contato

Escreva para <alarmanac@gmail.com> ou abra uma issue em
<https://github.com/Alarmanac/Alarmanac/issues>.
