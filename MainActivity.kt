package com.mu.photogalleryprivate
import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

data class Media(val uri:Uri,val name:String,val album:String,val video:Boolean)
class MainActivity:ComponentActivity(){ override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{Gallery()}} }

@Composable fun Gallery(){
 val ctx= LocalContext.current
 var items by remember{mutableStateOf(listOf<Media>())}
 var page by remember{mutableStateOf("Photos")}
 var chosen by remember{mutableStateOf<Media?>(null)}
 var query by remember{mutableStateOf("")}
 var search by remember{mutableStateOf(false)}
 var hindi by remember{mutableStateOf(false)}
 var dark by remember{mutableStateOf(false)}
 var fav by remember{mutableStateOf(setOf<String>())}
 fun load(){
  val result= mutableListOf<Media>()
  val uri=MediaStore.Files.getContentUri("external")
  val p=arrayOf(MediaStore.Files.FileColumns._ID,MediaStore.Files.FileColumns.DISPLAY_NAME,MediaStore.Files.FileColumns.MEDIA_TYPE,MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
  val s="${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
  val a=arrayOf("1","3")
  ctx.contentResolver.query(uri,p,s,a,"${MediaStore.Files.FileColumns.DATE_ADDED} DESC")?.use{c->
   while(c.moveToNext()){
    val id=c.getLong(0); val video=c.getInt(2)==3
    val base=if(video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    result.add(Media(ContentUris.withAppendedId(base,id),c.getString(1)?: "Media",if(c.isNull(3)) "Other" else c.getString(3),video))
   }
  }; items=result
 }
 val perms=if(Build.VERSION.SDK_INT>=33) arrayOf(Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
 val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()){ if(it.values.any{v->v}) load() }
 LaunchedEffect(Unit){if(perms.all{ctx.checkSelfPermission(it)==PackageManager.PERMISSION_GRANTED})load() else ask.launch(perms)}
 MaterialTheme(colorScheme=if(dark) darkColorScheme() else lightColorScheme()){
  Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)){
   Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Text("M U.",style=MaterialTheme.typography.headlineSmall);Text("Photo Gallery Private")}
    IconButton(onClick={search=!search}){Icon(Icons.Default.Search,null)}
    TextButton(onClick={hindi=!hindi}){Text(if(hindi)"EN" else "हि")}
    IconButton(onClick={dark=!dark}){Icon(Icons.Default.DarkMode,null)}
   }
   if(search) OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(horizontal=12.dp),label={Text(if(hindi)"फोटो खोजें" else "Search photos")})
   ScrollableTabRow(selectedTabIndex=listOf("Photos","Albums","Videos","Favorites","Private","Settings").indexOf(page)){
    listOf("Photos","Albums","Videos","Favorites","Private","Settings").forEach{Tab(page==it,{page=it},text={Text(when(it){"Photos"->if(hindi)"फोटो" else it;"Albums"->if(hindi)"एल्बम" else it;"Videos"->if(hindi)"वीडियो" else it;"Favorites"->if(hindi)"पसंदीदा" else it;"Private"->"Private";else->if(hindi)"सेटिंग" else it})})}
   }
   if(chosen!=null){
    Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick={chosen=null}){Icon(Icons.Default.ArrowBack,null)};Text(chosen!!.name)}
    AsyncImage(chosen!!.uri,null,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
   } else when(page){
    "Private"->Column(Modifier.fillMaxSize().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
     Icon(Icons.Default.Lock,null,Modifier.size(54.dp));Text(if(hindi)"प्राइवेट वॉल्ट" else "Private Vault",style=MaterialTheme.typography.headlineSmall)
     Text(if(hindi)"सुरक्षित एन्क्रिप्टेड वॉल्ट अगले संस्करण में जोड़ा जाएगा। अभी निजी फोटो यहां न रखें।" else "Encrypted PIN vault is not implemented in this starter build. Do not store sensitive photos here yet.")
    }
    "Settings"->Column(Modifier.padding(20.dp)){Text(if(hindi)"सेटिंग" else "Settings",style=MaterialTheme.typography.headlineSmall);Row(verticalAlignment=Alignment.CenterVertically){Text("Dark theme",Modifier.weight(1f));Switch(dark,{dark=it})};Row(verticalAlignment=Alignment.CenterVertically){Text("हिंदी / English",Modifier.weight(1f));Switch(hindi,{hindi=it})}}
    "Albums"->LazyVerticalGrid(GridCells.Fixed(2)){items(items.map{it.album}.distinct()){a->Card(Modifier.padding(8.dp).fillMaxWidth().clickable{query=a;page="Photos"}){Column(Modifier.padding(16.dp)){Icon(Icons.Default.Folder,null);Text(a);Text("${items.count{it.album==a}} items")}}}}
    else->{
     val visible=items.filter{(page!="Videos"||it.video)&&(page!="Favorites"||fav.contains(it.uri.toString()))&&(query.isBlank()||it.name.contains(query,true)||it.album.contains(query,true))}
     if(visible.isEmpty()) Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){Text(if(hindi)"कोई फोटो नहीं मिली — अनुमति दें" else "No media found. Allow photo access.")}
     else LazyVerticalGrid(GridCells.Fixed(3),contentPadding=PaddingValues(3.dp)){items(visible,key={it.uri.toString()}){m->Box(Modifier.padding(2.dp).aspectRatio(1f).clickable{chosen=m}){AsyncImage(m.uri,m.name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop);if(m.video)Icon(Icons.Default.PlayCircle,null,Modifier.align(Alignment.Center),tint=Color.White);IconButton(onClick={fav=if(fav.contains(m.uri.toString()))fav-m.uri.toString() else fav+m.uri.toString()},Modifier.align(Alignment.TopEnd)){Icon(Icons.Default.Favorite,null,tint=if(fav.contains(m.uri.toString()))Color.Red else Color.White)}}}}
    }
   }
  }
 }
}
