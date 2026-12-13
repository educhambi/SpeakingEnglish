/** Built-in copy of the course content, used when the content/ folder is not found. Generated from content/*.txt */
final class DefaultContent {
    private DefaultContent() {}
    static String get(String id) {
        switch (id) {
            case "flashcards": return FLASHCARDS;
            case "sentences": return SENTENCES;
            case "questions": return QUESTIONS;
            case "phrases": return PHRASES;
            case "songs": return SONGS;
            default: return "";
        }
    }
    private static final String FLASHCARDS = """
        # level|cue|answers|image
        # BASIC = objects (picture)   MEDIUM = verbs (picture)   ADVANCED = clues (no picture)
        basic||Apple|apple.jpg
        basic||Bag/Backpack|bag.png
        basic||Bed|bed.jpg
        basic||Book|book.jpg
        basic||Car|car.jpg
        basic||Chair|chair.jpg
        basic||Clock/Alarm clock|clock.png
        basic||Computer|computer.jpg
        basic||Cup/Mug/Coffee cup|cup.png
        basic||Door|door.jpg
        basic||Glasses/Eyeglasses|glasses.jpg
        basic||House/Home|house.jpg
        basic||Key|key.jpg
        basic||Pen|pen.jpg
        basic||Phone/Cell phone/Cellphone/Smartphone/Mobile phone|phone.jpg
        basic||Shirt|shirt.jpg
        basic||Table|table.jpg
        basic||Wallet|wallet.jpg
        basic||Water/Glass of water|water.jpg
        basic||Window|window.jpg
        medium||Play|play.jpg
        medium||Eat|eat.jpg
        medium||Read|read.jpg
        medium||Sing|sing.jpg
        medium||Write|write.jpg
        medium||Sleep|sleep.jpg
        medium||Run|run.jpg
        medium||Talk|talk.jpg
        medium||Dance|dance.jpg
        medium||Listen|listen.jpg
        medium||Speak|speak.jpg
        medium||Ask|ask.jpg
        medium||Answer|answer.jpg
        medium||Learn|learn.jpg
        medium||Teach|teach.jpg
        medium||Practice|practice.jpg
        advanced|A doctor for animals|Veterinarian/Vet|Veterinarian.jpg
        advanced|The place where airplanes land|Airport|Airport.jpg
        advanced|To make something better|Improve|Improve.jpg
        advanced|A word for something extremely big|Enormous/Huge/Gigantic|Enormous.jpg
        advanced|The feeling of being very happy|Joy/Happiness|Joy.jpg
        advanced|The opposite of borrow|Lend|Lend.jpg
        advanced|A building where you watch movies|Cinema/Theater/Theatre|Cinema.jpg
        advanced|Not easy, hard to do|Difficult|Difficult.jpg
        advanced|The money you earn from your job|Salary/Wage|Salary.jpg
        advanced|A person you work with|Colleague/Coworker|Colleague.jpg
        advanced|To say sorry|Apologize/Apologise|Apologize.jpg
        advanced|The study of numbers|Mathematics/Math/Maths|Mathematics.jpg
        advanced|You borrow books here|Library|Library.jpg
        advanced|The opposite of hot|Cold|Cold.jpg
        advanced|You wear them on your feet|Shoes|Shoes.jpg
        advanced|The day after Monday|Tuesday|Tuesday.jpg
        advanced|To achieve something you wanted to do|Accomplish/Achieve|Accomplish.jpg
        advanced|It shines in the sky at night|Moon|Moon.jpg
        advanced|The first meal of the day|Breakfast|Breakfast.jpg
        advanced|A person who teaches at school|Teacher|Teacher.jpg
        advanced|Cold white snow falls in this season|Winter|Winter.jpg
        """;

    private static final String SENTENCES = """
        # Put the words in order.   level|cue (shuffled words)|answers|image
        basic|happy / am / I|I am happy.|dance.jpg
        basic|apples / I / like|I like apples.|apple.jpg
        basic|a teacher / is / She|She is a teacher.|teach.jpg
        basic|a dog / have / I|I have a dog.|Ihaveadog.jpg
        basic|football / plays / He|He plays football.|Heplaysfootball.jpg
        basic|is / Ana / name / My|My name is Ana.|Mynameisana.jpg
        basic|at home / are / They|They are at home.|house.jpg
        basic|English / study / We|We study English.|practice.jpg
        basic|a book / read / I|I read a book.|read.jpg
        basic|with her cat / plays / She|She plays with her cat.|play.jpg
        basic|a key / have / I|I have a key.|key.jpg
        basic|a pen / has / She|She has a pen.|pen.jpg
        basic|is / my phone / This|This is my phone.|phone.jpg
        basic|is / a car / This|This is a car.|car.jpg
        basic|open / The window / is|The window is open.|window.jpg
        basic|water / drink / I|I drink water.|water.jpg
        basic|a shirt / wears / He|He wears a shirt.|shirt.jpg
        basic|in my bed / sleep / I|I sleep in my bed.|bed.jpg
        basic|is / The book / on the table|The book is on the table.|book.jpg
        basic|on the desk / is / The clock|The clock is on the desk.|clock.png
        basic|green / My bag / is|My bag is green.|bag.png
        basic|a computer / use / I|I use a computer.|computer.jpg
        basic|is / brown / My wallet|My wallet is brown.|wallet.jpg
        basic|a chair / sit on / I|I sit on a chair.|chair.jpg
        basic|a cup of coffee / have / I|I have a cup of coffee.|cup.png
        basic|glasses / wear / I|I wear glasses.|glasses.jpg
        basic|is / The door / brown|The door is brown.|door.jpg
        basic|is / She / running|She is running.|run.jpg
        basic|a song / sings / She|She sings a song.|sing.jpg
        basic|is / The table / old|The table is old.|table.jpg
        medium|night / a book / reads / every / She|She reads a book every night./Every night she reads a book.|read.jpg
        medium|to school / walks / He / morning / every|He walks to school every morning./Every morning he walks to school.|Hewalkstoschool.jpg
        medium|listen / to / I / music / like / to|I like to listen to music.|listen.jpg
        medium|is / The / sleeping / cat / on the sofa|The cat is sleeping on the sofa.|Thecatissleepingonthesofa.jpg
        medium|doing / you / are / What|What are you doing?|Whatareyoudoing.jpg
        medium|dinner / we / at seven / eat|We eat dinner at seven./At seven we eat dinner.|eat.jpg
        medium|can / She / very well / sing|She can sing very well.|sing.jpg
        medium|My / lives / sister / in a big city|My sister lives in a big city.|Mysisterlivesinbigcity.jpg
        medium|is / dancing / She / in the living room|She is dancing in the living room.|dance.jpg
        medium|talking / is / on the phone / She|She is talking on the phone.|talk.jpg
        medium|to write / likes / in her notebook / She|She likes to write in her notebook.|write.jpg
        medium|English / the children / teaches / to / She|She teaches English to the children.|teach.jpg
        medium|runs / every morning / She / through the village|She runs through the village every morning./Every morning she runs through the village.|run.jpg
        medium|a question / has / She / about the lesson|She has a question about the lesson.|ask.jpg
        medium|answering / is / a question / She|She is answering a question.|answer.jpg
        medium|for the exam / is / studying / She|She is studying for the exam.|practice.jpg
        medium|to draw / how / learn / We|We learn how to draw.|learn.jpg
        medium|is / in class / sleeping / She|She is sleeping in class.|sleep.jpg
        medium|an old key / found / I|I found an old key.|key.jpg
        medium|every day / a glass of water / drinks / He|He drinks a glass of water every day./Every day he drinks a glass of water.|water.jpg
        medium|in the wardrobe / puts / She / her shirt|She puts her shirt in the wardrobe.|shirt.jpg
        advanced|will / stay / If / we / at home / it rains|If it rains, we will stay at home./We will stay at home if it rains.|window.jpg
        advanced|been / has / to London / never / She|She has never been to London.|Shehasbeentolondon.jpg
        advanced|lived / have / for ten years / I / here|I have lived here for ten years.|house.jpg
        advanced|wish / I / could / I / fly|I wish I could fly.|iwishicouldfly.jpg
        advanced|The / by / book / was / a famous author / written|The book was written by a famous author.|book.jpg
        advanced|that / told / tired / she / me / She / was|She told me that she was tired.|sleep.jpg
        advanced|better / This / is / than / that one / much|This is much better than that one.|Thisismuchbetterthanthatone.jpg
        advanced|finished / you / Have / yet / your homework|Have you finished your homework yet?|practice.jpg
        advanced|been / The door / has / locked / since morning|The door has been locked since morning.|door.jpg
        advanced|my wallet / lost / have / I|I have lost my wallet.|wallet.jpg
        advanced|more money / If / I had / I would / a new computer / buy|If I had more money, I would buy a new computer./I would buy a new computer if I had more money.|computer.jpg
        advanced|for two years / been / learning / have / I / to draw|I have been learning to draw for two years.|learn.jpg
        advanced|my glasses / find / can't / I|I can't find my glasses.|glasses.jpg
        advanced|left / my phone / at home / I|I left my phone at home.|phone.jpg
        """;

    private static final String QUESTIONS = """
        # level|question :: guidance for the answer|answers|image
        basic|How are you? :: say that you are fine|I'm fine, thank you./I am fine, thank you.|HowareYouiamfine.jpg
        basic|Are you a student? :: say yes|Yes, I am.|practice.jpg
        basic|Do you like pizza? :: say yes|Yes, I do.|DoYoulikePizza.jpg
        basic|Where are you from? :: say that you are from Bolivia|I'm from Bolivia./I am from Bolivia.|Iamfrombolivia.jpg
        basic|What color is the sky? :: say that it is blue|It's blue./It is blue./The sky is blue.|WhatcoloristheSky.jpg
        basic|Can you swim? :: say yes|Yes, I can.|CanYouSwim.jpg
        basic|Do you have a pet? :: say yes|Yes, I do.|play.jpg
        basic|Is the sun hot? :: say yes|Yes, it is.|Isthesunhot.jpg
        basic|What is this? :: say that it is a key|It's a key./It is a key./This is a key.|key.jpg
        basic|What is this? :: say that it is an apple|It's an apple./It is an apple./This is an apple.|apple.jpg
        basic|What is it? :: say that it is a book|It's a book./It is a book./This is a book.|book.jpg
        basic|What do you see? :: say that you see a chair|I see a chair./It's a chair./It is a chair.|chair.jpg
        basic|What is this? :: say that it is a car|It's a car./It is a car./This is a car.|car.jpg
        basic|What is it? :: say that it is a door|It's a door./It is a door./This is a door.|door.jpg
        basic|What is this? :: say that it is a house|It's a house./It is a house./This is a house.|house.jpg
        basic|What do you see? :: say that you see a table|I see a table./It's a table./It is a table.|table.jpg
        basic|What is it? :: say that it is a clock|It's a clock./It is a clock./This is a clock.|clock.png
        basic|What is this? :: say that it is a phone|It's a phone./It is a phone./This is a phone.|phone.jpg
        basic|What is she doing? :: say that she is reading|She's reading./She is reading./She is reading a book.|read.jpg
        basic|What is she doing? :: say that she is sleeping|She's sleeping./She is sleeping.|sleep.jpg
        basic|What is she doing? :: say that she is dancing|She's dancing./She is dancing.|dance.jpg
        basic|What is she doing? :: say that she is eating|She's eating./She is eating.|eat.jpg
        basic|What is she doing? :: say that she is writing|She's writing./She is writing.|write.jpg
        basic|What is she doing? :: say that she is singing|She's singing./She is singing.|sing.jpg
        basic|What is she doing? :: say that she is running|She's running./She is running.|run.jpg
        basic|What is she doing? :: say that she is listening to music|She's listening to music./She is listening to music./She is listening.|listen.jpg
        basic|What is she doing? :: say that she is teaching|She's teaching./She is teaching.|teach.jpg
        basic|What is she doing? :: say that she is talking on the phone|She's talking on the phone./She is talking on the phone./She is talking.|talk.jpg
        basic|What color is the car? :: say that it is blue|It's blue./It is blue./The car is blue.|car.jpg
        basic|What color is the apple? :: say that it is red|It's red./It is red./The apple is red.|apple.jpg
        basic|What color is the bag? :: say that it is green|It's green./It is green./The bag is green.|bag.png
        basic|What color is the shirt? :: say that it is white|It's white./It is white./The shirt is white.|shirt.jpg
        basic|Is the window open? :: say yes|Yes, it is.|window.jpg
        medium|Where do you live? :: say that you live in a small town|I live in a small town.|house.jpg
        medium|What time do you wake up? :: say that you wake up at seven|I wake up at seven.|clock.png
        medium|What did you do yesterday? :: say that you watched a movie|I watched a movie.|Iwatchedamovie.jpg
        medium|What are you doing now? :: say that you are studying English|I'm studying English./I am studying English.|practice.jpg
        medium|Why are you learning English? :: say that you want to travel|Because I want to travel./I want to travel.|WhyAreYoulearningEnglish.jpg
        medium|How often do you exercise? :: say twice a week|I exercise twice a week.|run.jpg
        medium|What is your favorite food? :: say that it is pasta|My favorite food is pasta.|eat.jpg
        medium|Where were you last night? :: say that you were at home|I was at home.|bed.jpg
        medium|What do you use to write? :: say that you use a pen|I use a pen./I use a pen to write.|pen.jpg
        medium|What do you use to call your friends? :: say that you use your phone|I use my phone./I use my phone to call my friends.|phone.jpg
        medium|Where do you keep your money? :: say that you keep it in your wallet|I keep it in my wallet./I keep my money in my wallet.|wallet.jpg
        medium|What do you carry to school? :: say that you carry a bag|I carry a bag./I carry my bag./I carry a backpack./I carry my backpack.|bag.png
        medium|What do you drink every day? :: say that you drink water|I drink water.|water.jpg
        medium|What do you wear to see better? :: say that you wear glasses|I wear glasses.|glasses.jpg
        medium|What do you do on the computer? :: say that you study English|I study English./I study English on the computer.|computer.jpg
        medium|How do you open the door? :: say that you use a key|I use a key./I use a key to open the door.|door.jpg
        medium|Where do you put your shirt? :: say that you put it in the wardrobe|I put it in the wardrobe./I put it in the closet.|shirt.jpg
        medium|What do you sit on at the table? :: say that you sit on a chair|I sit on a chair.|table.jpg
        medium|What do you drink in the morning? :: say that you drink coffee|I drink coffee./I drink coffee in the morning.|cup.png
        medium|Do you like to read? :: say yes|Yes, I do./Yes, I like to read.|read.jpg
        medium|Can you dance? :: say yes|Yes, I can.|dance.jpg
        medium|What can you see through the window? :: say that you can see the hills|I can see the hills./I can see the mountains./I can see the countryside.|window.jpg
        advanced|What would you do if you won the lottery? :: say that you would travel the world|I would travel the world.|WhatwouldYoudoifYouwonthelottery.jpg
        advanced|Have you ever been to another country? :: say that you have never been abroad|No, I have never been abroad.|Youeverbeentoanothercountry.jpg
        advanced|How long have you been studying English? :: say for two years|I have been studying English for two years.|practice.jpg
        advanced|What do you think about learning online? :: say that it is very convenient|I think it is very convenient.|computer.jpg
        advanced|Could you tell me where the station is? :: say that it is next to the bank|It is next to the bank.|CouldYoutellmethestationis.jpg
        advanced|What are you going to do next weekend? :: say that you are going to visit your family|I am going to visit my family.|house.jpg
        advanced|Do you prefer coffee or tea? :: say that you prefer tea|I prefer tea.|cup.png
        advanced|What was the best day of your life? :: say that it was your birthday|It was my birthday.|ItwasMyBirthday.jpg
        advanced|Would you rather read a book or watch a movie? :: say that you would rather read a book|I would rather read a book./I'd rather read a book.|book.jpg
        advanced|What would you do if you lost your wallet? :: say that you would call the bank|I would call the bank./I'd call the bank.|wallet.jpg
        advanced|What would you do if you lost your keys? :: say that you would ask for help|I would ask for help./I'd ask for help.|key.jpg
        advanced|What have you learned this year? :: say that you have learned to draw|I have learned to draw./I've learned to draw.|learn.jpg
        advanced|How would you like to travel? :: say that you would like to travel by car|I would like to travel by car./I'd like to travel by car.|car.jpg
        advanced|Why do you wear glasses? :: say that you cannot see well without them|I cannot see well without them./I can't see well without them.|glasses.jpg
        # [ask] lines: the student must ASK the question.  [ask] what to ask|the question(s) to write or say|image
        basic|[ask] Ask what this is|What is this?/What's this?|key.jpg
        basic|[ask] Ask someone's name|What is your name?/What's your name?|talk.jpg
        basic|[ask] Ask how someone is|How are you?|dance.jpg
        basic|[ask] Ask where someone is from|Where are you from?|Iamfrombolivia.jpg
        basic|[ask] Ask if someone has a pet|Do you have a pet?/Have you got a pet?|play.jpg
        basic|[ask] Ask what she is doing|What is she doing?/What's she doing?|read.jpg
        basic|[ask] Ask if someone likes apples|Do you like apples?|apple.jpg
        basic|[ask] Ask what color the car is|What color is the car?/What colour is the car?|car.jpg
        basic|[ask] Ask if the window is open|Is the window open?|window.jpg
        basic|[ask] Ask if someone is a student|Are you a student?|practice.jpg
        medium|[ask] Ask what time it is|What time is it?/What's the time?|clock.png
        medium|[ask] Ask where someone lives|Where do you live?|house.jpg
        medium|[ask] Ask how much it costs|How much is it?/How much does it cost?|wallet.jpg
        medium|[ask] Ask what someone is drinking|What are you drinking?|cup.png
        medium|[ask] Ask what someone does every morning|What do you do every morning?|run.jpg
        medium|[ask] Ask if someone can sing|Can you sing?|sing.jpg
        medium|[ask] Ask what someone is reading|What are you reading?|book.jpg
        medium|[ask] Ask whose pen it is|Whose pen is this?/Whose pen is it?|pen.jpg
        medium|[ask] Ask where the key is|Where is the key?/Where's the key?|key.jpg
        medium|[ask] Ask why someone is learning English|Why are you learning English?|learn.jpg
        medium|[ask] Ask if someone likes to dance|Do you like to dance?|dance.jpg
        medium|[ask] Ask what someone wants to eat|What do you want to eat?|eat.jpg
        advanced|[ask] Ask how long someone has lived here|How long have you lived here?|house.jpg
        advanced|[ask] Ask if someone has ever been abroad|Have you ever been abroad?/Have you ever been to another country?|car.jpg
        advanced|[ask] Ask what someone would do if they lost their wallet|What would you do if you lost your wallet?|wallet.jpg
        advanced|[ask] Ask politely to use someone's computer|Could I use your computer, please?/Can I use your computer, please?|computer.jpg
        advanced|[ask] Ask what someone thinks about learning online|What do you think about learning online?|computer.jpg
        advanced|[ask] Ask if someone prefers coffee or tea|Do you prefer coffee or tea?|cup.png
        advanced|[ask] Ask how long someone has been studying English|How long have you been studying English?|practice.jpg
        advanced|[ask] Ask what someone is going to do next weekend|What are you going to do next weekend?|house.jpg
        advanced|[ask] Ask if someone would rather read a book or watch a movie|Would you rather read a book or watch a movie?|book.jpg
        advanced|[ask] Ask politely where the station is|Could you tell me where the station is?/Excuse me, where is the station?|CouldYoutellmethestationis.jpg
        """;

    private static final String PHRASES = """
        # level|situation|answers|image
        basic|Greet someone in the morning|Good morning!/Good morning|window.jpg
        basic|Say goodbye|Goodbye!/Bye!/Goodbye/Bye|door.jpg
        basic|Say thank you|Thank you!/Thanks!/Thank you/Thanks|ThanksYou.jpg
        basic|Ask someone's name|What is your name?/What's your name?|talk.jpg
        basic|Say that you are sorry|I'm sorry./I am sorry./Sorry.|IamSorry.jpg
        basic|Say that you do not understand|I don't understand./I do not understand.|ask.jpg
        basic|Ask for help|Can you help me?/Please help me.|PleaseaHelp.jpg
        basic|Say good night|Good night!/Good night|bed.jpg
        basic|Say that you are tired|I'm tired./I am tired.|sleep.jpg
        basic|Say that you like music|I like music./I love music.|listen.jpg
        basic|Ask for a glass of water|Can I have some water, please?/Can I have a glass of water, please?/Water, please.|water.jpg
        basic|Say that this is your house|This is my house./This is my home.|house.jpg
        basic|Say that you like to read|I like to read./I like reading.|read.jpg
        basic|Say that you like to dance|I like to dance./I like dancing.|dance.jpg
        basic|Say that you can sing|I can sing.|sing.jpg
        medium|Ask for the price|How much is this?/How much does it cost?|wallet.jpg
        medium|Order a coffee politely|Can I have a coffee, please?/I would like a coffee, please.|cup.png
        medium|Ask where the bathroom is|Where is the bathroom?/Where is the restroom?|door.jpg
        medium|Ask someone to repeat|Could you repeat that, please?/Can you repeat that, please?/Please repeat that.|listen.jpg
        medium|Say that you are lost|I'm lost./I am lost.|IamLost.jpg
        medium|Ask what time it is|What time is it?/What's the time?|clock.png
        medium|Ask someone to speak slowly|Could you speak more slowly, please?/Can you speak slowly, please?/Please speak slowly.|speak.jpg
        medium|Say that you are hungry|I'm hungry./I am hungry.|eat.jpg
        medium|Ask someone to open the window|Can you open the window, please?/Could you open the window, please?/Please open the window.|window.jpg
        medium|Say that you lost your key|I lost my key./I have lost my key./I've lost my key.|key.jpg
        medium|Ask to borrow a pen|Can I borrow a pen, please?/Could I borrow a pen, please?/May I borrow a pen, please?|pen.jpg
        medium|Ask someone to sit down|Please sit down./Please have a seat./Take a seat, please.|chair.jpg
        medium|Say that you like someone's shirt|I like your shirt./I love your shirt./That's a nice shirt./That is a nice shirt.|shirt.jpg
        medium|Ask to use someone's phone|Can I use your phone, please?/Could I use your phone, please?/May I use your phone, please?|phone.jpg
        medium|Ask someone to turn on the computer|Can you turn on the computer, please?/Could you turn on the computer, please?/Please turn on the computer.|computer.jpg
        medium|Say that you need your glasses|I need my glasses.|glasses.jpg
        medium|Say that your bag is heavy|My bag is heavy./My backpack is heavy.|bag.png
        medium|Say that you are sleepy|I'm sleepy./I am sleepy.|sleep.jpg
        advanced|Ask politely for the bill at a restaurant|Could I have the bill, please?/Can I have the check, please?/Could we have the check, please?|CouldIhaveBill.jpg
        advanced|Say that you will think about it|I'll think about it./I will think about it.|ask.jpg
        advanced|Politely disagree|I'm afraid I disagree./I see your point, but I disagree.|answer.jpg
        advanced|Ask how to get to the station|How do I get to the station?/Could you tell me how to get to the station?|car.jpg
        advanced|Say that you are looking forward to it|I'm looking forward to it./I am looking forward to it.|dance.jpg
        advanced|Offer to help someone|Would you like some help?/Can I help you?/How can I help you?|WouldyouLikeSomeHelp.jpg
        advanced|Say that it is nice to meet someone|It's nice to meet you./Nice to meet you./It is nice to meet you.|ItisNicetoMeetYou.jpg
        advanced|Apologize for being late|Sorry I'm late./Sorry for being late./I'm sorry for being late.|clock.png
        advanced|Ask to borrow someone's phone for a minute|Could I borrow your phone for a minute, please?/Could I borrow your phone for a minute?/Can I borrow your phone for a minute?|phone.jpg
        advanced|Say that you cannot find your glasses|I can't find my glasses./I cannot find my glasses.|glasses.jpg
        advanced|Say that you left your bag at home|I left my bag at home./I have left my bag at home./I've left my bag at home.|bag.png
        advanced|Politely ask someone to close the door|Would you mind closing the door?/Could you close the door, please?/Could you please close the door?|door.jpg
        advanced|Say that you have lost your wallet|I've lost my wallet./I have lost my wallet.|wallet.jpg
        """;

    private static final String SONGS = """
        # Public-domain songs only.   level|song title :: line|the line to sing|image
        basic|Twinkle, Twinkle, Little Star :: line 1|Twinkle, twinkle, little star,|
        basic|Twinkle, Twinkle, Little Star :: line 2|How I wonder what you are!|
        basic|Twinkle, Twinkle, Little Star :: line 3|Up above the world so high,|
        basic|Twinkle, Twinkle, Little Star :: line 4|Like a diamond in the sky.|
        basic|Row, Row, Row Your Boat :: line 1|Row, row, row your boat,|
        basic|Row, Row, Row Your Boat :: line 2|Gently down the stream.|
        basic|Row, Row, Row Your Boat :: line 3|Merrily, merrily, merrily, merrily,|
        basic|Row, Row, Row Your Boat :: line 4|Life is but a dream.|
        medium|Jingle Bells :: line 1|Dashing through the snow,|
        medium|Jingle Bells :: line 2|In a one horse open sleigh,|
        medium|Jingle Bells :: line 3|O'er the fields we go,|
        medium|Jingle Bells :: line 4|Laughing all the way.|
        medium|London Bridge :: line 1|London Bridge is falling down,|
        medium|London Bridge :: line 2|Falling down, falling down,|
        medium|London Bridge :: line 3|My fair lady.|
        medium|London Bridge :: line 4|Take a key and lock her up.|
        advanced|Amazing Grace :: line 1|Amazing grace, how sweet the sound,|
        advanced|Amazing Grace :: line 2|That saved a wretch like me.|
        advanced|Amazing Grace :: line 3|I once was lost, but now am found,|
        advanced|Amazing Grace :: line 4|Was blind, but now I see.|
        advanced|Silent Night :: line 1|Silent night, holy night,|
        advanced|Silent Night :: line 2|All is calm, all is bright,|
        advanced|Silent Night :: line 3|Sleep in heavenly peace.|
        """;
}
