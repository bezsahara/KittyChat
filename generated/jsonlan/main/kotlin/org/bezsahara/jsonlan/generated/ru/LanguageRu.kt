package org.bezsahara.jsonlan.generated.ru

import org.bezsahara.jsonlan.generated.Comm
import org.bezsahara.jsonlan.generated.Language

class LanguageRu : Language() {
    override val youAreRegistered: String get() = "Теперь вы зарегистрированы!"
    
    override val wrongPass: String get() = "Неверный пароль!"
    
    override val wrongRegistration: String get() = "Сначала нужно зарегистрироваться, чтобы взаимодействовать с ботом. Отправьте `/start [pass]`"
    
    override fun aboutMe(name: String?, id: Long, now: Long, max: Long): String = "Привет, ${name}. Ваш id: ${id}. Осталось токенов: ${now}/${max}"
    
    override val changeLangQ: String get() = "Выберите язык!"
    
    override val langName: String get() = "Русский"
    
    override val newLang: String get() = "Язык изменён на русский"
    
    override val convNotStarted: String get() = "У вас нет активного диалога! Начните его командой /talk"
    
    override val groupMediaNotSupported: String get() = "Несколько изображений в одном сообщении не поддерживаются! Отправляйте по одному фото."
    
    override val generatingResp: String get() = "ИИ генерирует ответ, подождите ...."
    
    override val cancel: String get() = "Отмена"
    
    override val cannotCancelResp: String get() = "Невозможно отменить этот ответ!"
    
    override val cancelled: String get() = "Ответ отменён!"
    
    override val respInProgress: String get() = "Нужно подождать, пока ответ будет создан! Вы можете отменить его, если хотите"
    
    override val thinkEnabled: String get() = "Вы включили режим размышления. Чтобы отключить, отправьте /cancel_think"
    
    override val thinkCancelled: String get() = "Вы отключили режим размышления."
    
    override val respCancelTry: String get() = "Нечего отменять"
    
    override val commands: List<Comm> = listOf(CommRu(), CommRu2(), CommRu3(), CommRu4(), CommRu5())
    
    override val convAlreadyStarted: String get() = "У вас уже есть активный диалог! Вы можете остановить его командой /stop"
    
    override val convBegin: String get() = "Диалог начат, отправляйте сообщения или фото (до 3 за раз). И терпеливо ждите ответа ИИ!"
    
    override val convStop: String get() = "Диалог остановлен! Чтобы начать снова, отправьте /talk"
    
    override val outOfTokens: String get() = "You have used up your tokens! Come back later."
}