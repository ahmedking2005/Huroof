package com.ahmed.huroof.engine

/**
 * Bundled offline dictionaries, frequency-ranked (most frequent first).
 * Standard Arabic + common Egyptian dialect + everyday English.
 * Everything is on-device; there is no server and no INTERNET permission.
 */
object DictionaryData {

    val ARABIC_WORDS: List<String> = """
        في,من,إلى,على,أن,إن,ما,لا,لم,لن,هو,هي,كان,يكون,هذا,هذه,ذلك,تلك,مع,عن,بعد,قبل,عند,لدى,
        بين,غير,كل,أي,حتى,إذا,لو,لكن,بل,ثم,أو,و,قد,لقد,تم,كون,ذو,ذات,أنا,أنت,نحن,هم,هن,أنتِ,
        السلام,عليكم,الله,شكرا,الحمد,لله,شاء,صباح,الخير,مساء,النور,أهلا,سهلا,مرحبا,نعم,عفوا,آسف,
        مبروك,بالتوفيق,يرحمك,يسلمك,تفضل,اتفضل,حاضر,طيب,تمام,كويس,حلو,جميل,كبير,صغير,جديد,قديم,
        سريع,بطيء,سهل,صعب,قريب,بعيد,كتير,قليل,جدا,اوي,قوي,دلوقتي,النهاردة,بكرة,امبارح,امتى,فين,
        ازاي,ليه,علشان,عشان,كده,ايه,مين,كام,واحد,اتنين,تلاتة,اربعة,خمسة,ستة,سبعة,تمانية,تسعة,عشرة,
        عايز,عاوز,رايح,جاي,عارف,فاهم,شايف,سامع,قاعد,واقف,نايم,صاحي,بيعمل,بيقول,بيروح,بييجي,بياكل,
        بيشرب,بيكتب,بيقرا,بيشتغل,بيحب,بيكره,عنده,عندي,معايا,معاك,ليا,ليك,فيه,فيها,منه,منها,عليه,عليها,
        يوم,ليلة,اسبوع,شهر,سنة,وقت,ساعة,دقيقة,مكان,بيت,شغل,مدرسة,جامعة,شارع,عربية,موبايل,فلوس,اكل,
        شرب,ماية,قهوة,شاي,سكر,ملح,خبز,رز,لحمة,فراخ,سمك,خضار,فاكهة,ناس,ناس,راجل,ست,ولد,بنت,طفل,
        صاحب,صديق,اخ,اخت,اب,ام,عيلة,اهل,حب,قلب,عقل,عين,ايد,رجل,راس,وش,ضهر,بطن,صحة,مرض,دكتور,
        مستشفى,علاج,دواء,نوم,صحيان,تعب,راحة,فرح,حزن,خوف,امل,حلم,حقيقة,كلام,صوت,صورة,كتاب,قلم,
        ورقة,باب,شباك,كرسي,ترابيزة,سرير,اوضة,مطبخ,حمام,سوق,محل,محل,سعر,تخفيض,عرض,طلب,اجابة,سؤال,
        مشكلة,حل,فكرة,موضوع,حكاية,خبر,معلومة,برنامج,تطبيق,موقع,نت,رسالة,مكالمة,رقم,عنوان,اسم,عمر,
        بلد,مدينة,قرية,مصر,القاهرة,اسكندرية,حكومة,شعب,جيش,شرطة,قانون,حق,واجب,حرية,عدالة,سلام,حرب,
        دنيا,آخرة,دين,صلاة,صوم,زكاة,حج,قرآن,حديث,نبي,رسول,مسجد,كنيسة,عيد,رمضان,فطار,سحور,مغرب,عشاء,
        فجر,ضهر,عصر,ليل,نهار,شمس,قمر,نجوم,سما,ارض,بحر,نيل,هوا,مطر,شتاء,صيف,ربيع,خريف,حر,برد
    """.trimIndent().replace("\n", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    val ENGLISH_WORDS: List<String> = """
        the,of,and,a,to,in,is,you,that,it,he,was,for,on,are,as,with,his,they,i,at,be,this,have,from,
        or,one,had,by,word,but,not,what,all,were,we,when,your,can,said,there,use,an,each,which,she,
        do,how,their,if,will,up,other,about,out,many,then,them,these,so,some,her,would,make,like,him,
        into,time,has,look,two,more,write,go,see,number,no,way,could,people,my,than,first,water,been,
        call,who,oil,its,now,find,long,down,day,did,get,come,made,may,part,hello,thanks,thank,please,
        yes,ok,good,morning,night,love,happy,home,work,school,family,friend,life,child,world,state,
        country,problem,hand,place,week,company,system,program,question,government,play,small,large,
        big,great,new,old,young,hot,cold,easy,hard,fast,slow,right,left,open,close,start,stop,help,
        need,want,know,think,feel,try,leave,call,ask,tell,seem,become,show,hear,give,play,run,move,
        live,bring,happen,write,sit,stand,lose,pay,meet,include,continue,set,learn,change,lead,
        understand,watch,follow,stop,create,speak,read,allow,add,spend,grow,walk,win,offer,remember,
        phone,message,email,today,tomorrow,yesterday,money,price,free,busy,ready,sorry,welcome,phone,
        book,food,water,coffee,tea,car,house,room,door,window,table,chair,mother,father,brother,sister
    """.trimIndent().replace("\n", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
