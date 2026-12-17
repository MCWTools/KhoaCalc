package com.khoa.calc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

class MainActivity : ComponentActivity() { override fun onCreate(b: Bundle?) { super.onCreate(b); setContent { MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF478BFF))) { KhoaCalcApp() } } } }

private class CalculatorViewModel : ViewModel() {
    var expression by mutableStateOf(""); private set
    var result by mutableStateOf("0"); private set
    var error by mutableStateOf<String?>(null); private set
    var angle by mutableStateOf("DEG"); private set
    var mode by mutableStateOf("Balanced"); private set
    var format by mutableStateOf(NumberFormatMode.NORMAL); private set
    var history by mutableStateOf(listOf<Pair<String,String>>()); private set
    private var ans = BigDecimal.ZERO; private var memory = BigDecimal.ZERO
    private val variables = linkedMapOf<String,BigDecimal>()
    fun key(k:String) { error=null; when(k) { "AC"->{expression="";result="0"}; "DEL"->expression=expression.dropLast(1); "="->calculate(); "DEG"->angle=if(angle=="DEG")"RAD" else "DEG"; "M+"->memory=memory.add(ans); "M-"->memory=memory.subtract(ans); "MR"->expression+=memory.stripTrailingZeros().toPlainString(); "MC"->memory=BigDecimal.ZERO; "MS"->memory=ans; "Ans"->expression+="Ans"; "×"->expression+="*"; "÷"->expression+="/"; "√"->expression+="sqrt("; else->expression+=k } }
    private fun calculate() { val source=expression.trim(); if(source.isBlank())return; viewModelScope.launch { try { val value=withContext(Dispatchers.Default){ExpressionEngine(variables.toMap(),ans,if(mode=="Accurate")120 else 60,angle).evaluate(source)}; ans=value; result=NumberFormatter.format(value,format); history=(listOf(source to result)+history).take(100) } catch(t:Throwable){error=t.message?:"Invalid expression"} } }
    fun restore(item:Pair<String,String>){expression=item.first;error=null}; fun cycleMode(){mode=when(mode){"Lite"->"Balanced";"Balanced"->"Accurate";else->"Lite"}}; fun cycleFormat(){format=NumberFormatMode.entries[(format.ordinal+1)%NumberFormatMode.entries.size]}
}

@Composable private fun KhoaCalcApp(vm:CalculatorViewModel=androidx.lifecycle.viewmodel.compose.viewModel()) {
    val rows=listOf(listOf("sin(","cos(","tan(","log(","ln("),listOf("√","(",")","^","÷"),listOf("7","8","9","×","M+"),listOf("4","5","6","-","M-"),listOf("1","2","3","+","MR"),listOf("0",".","Ans","=","AC"))
    Scaffold(containerColor=Color(0xFF090D18),bottomBar={NavigationBar(containerColor=Color(0xFF111827)){NavigationBarItem(true,{}, {Text("⌘")},label={Text("Calculator")});NavigationBarItem(false,{}, {Text("◷")},label={Text("History")});NavigationBarItem(false,{}, {Text("▦")},label={Text("Workspace")});NavigationBarItem(false,{}, {Text("⚙")},label={Text("Settings")})}}){pad->Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("KhoaCalc",color=Color.White,fontSize=27.sp,fontWeight=FontWeight.Bold);Spacer(Modifier.weight(1f));Text(vm.angle,color=Color(0xFF45D8E8),modifier=Modifier.clickable{vm.key("DEG")});Text(" ⋮",color=Color.White,fontSize=25.sp)};Spacer(Modifier.height(12.dp));Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){AssistChip(onClick=vm::cycleMode,label={Text(vm.mode)});AssistChip(onClick=vm::cycleFormat,label={Text(vm.format.name.lowercase().replaceFirstChar{it.uppercase()})})};Spacer(Modifier.height(10.dp));Column(Modifier.fillMaxWidth().weight(1f).background(Brush.linearGradient(listOf(Color(0xFF111827),Color(0xFF192338))),RoundedCornerShape(24.dp)).padding(18.dp),verticalArrangement=Arrangement.Bottom){Text(vm.expression.ifEmpty{"0"},color=Color(0xFF8995AB),fontSize=22.sp,modifier=Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),textAlign=TextAlign.End);Spacer(Modifier.height(10.dp));Text(vm.result,color=Color.White,fontSize=38.sp,fontWeight=FontWeight.Bold,modifier=Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),textAlign=TextAlign.End);vm.error?.let{Text(it,color=Color(0xFFFF7A90),fontSize=13.sp,modifier=Modifier.fillMaxWidth(),textAlign=TextAlign.End)}};Spacer(Modifier.height(8.dp));vm.history.take(3).forEach{item->Row(Modifier.fillMaxWidth().clickable{vm.restore(item)}.padding(4.dp),horizontalArrangement=Arrangement.SpaceBetween){Text(item.first,color=Color(0xFF8995AB),maxLines=1);Text(item.second,color=Color(0xFF45D8E8))}};rows.forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){row.forEach{key->val accent=key in setOf("=","AC","÷","×","+","-");Box(Modifier.weight(1f).padding(vertical=3.dp).height(52.dp).background(if(accent)Color(0xFF478BFF) else Color(0xFF111827),RoundedCornerShape(15.dp)).clickable{vm.key(key)},contentAlignment=Alignment.Center){Text(key,color=Color.White,fontSize=if(key.length>3)13.sp else 17.sp,fontWeight=FontWeight.SemiBold)}}}}}}
}
